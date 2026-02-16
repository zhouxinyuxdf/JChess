#!/bin/bash
# ==============================================================================
# Pikafish Engine Setup Script
# Downloads, builds, and installs Pikafish binary + NNUE file for local use.
#
# Usage:
#   ./setup.sh              # Auto-detect platform and build
#   ./setup.sh apple-silicon   # Force architecture (macOS ARM64)
#   ./setup.sh x86-64-bmi2     # Force architecture (Linux x86-64)
#
# Requirements:
#   - git
#   - C++ compiler (g++ or clang++)
#   - make
# ==============================================================================

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PIKAFISH_REPO="https://github.com/official-pikafish/Pikafish.git"
PIKAFISH_TAG="Pikafish-2026-01-02"
CLONE_DIR="$SCRIPT_DIR/pikafish-source"

echo "================================================="
echo "  Pikafish Engine Setup"
echo "================================================="
echo ""

# Detect or accept architecture
if [ -n "$1" ]; then
    ARCH="$1"
    echo "Using specified architecture: $ARCH"
else
    # Auto-detect platform
    KERNEL=$(uname -s)
    MACHINE=$(uname -m)

    echo "Detected: kernel=$KERNEL, machine=$MACHINE"

    if [ "$KERNEL" = "Darwin" ] && [ "$MACHINE" = "arm64" ]; then
        ARCH="apple-silicon"
    elif [ "$KERNEL" = "Darwin" ] && [ "$MACHINE" = "x86_64" ]; then
        ARCH="x86-64-bmi2"
    elif [ "$KERNEL" = "Linux" ] && [ "$MACHINE" = "x86_64" ]; then
        # Check for AVX2 support
        if grep -q avx2 /proc/cpuinfo 2>/dev/null; then
            if grep -q bmi2 /proc/cpuinfo 2>/dev/null; then
                ARCH="x86-64-bmi2"
            else
                ARCH="x86-64-avx2"
            fi
        elif grep -q sse4_1 /proc/cpuinfo 2>/dev/null; then
            ARCH="x86-64-sse41-popcnt"
        else
            ARCH="x86-64"
        fi
    elif [ "$KERNEL" = "Linux" ] && [ "$MACHINE" = "aarch64" ]; then
        ARCH="armv8-dotprod"
    else
        echo "ERROR: Unsupported platform: $KERNEL $MACHINE"
        echo "Please specify architecture manually: ./setup.sh <arch>"
        echo "Run 'make help' in Pikafish/src for supported architectures."
        exit 1
    fi

    echo "Auto-detected architecture: $ARCH"
fi

echo ""

# Step 1: Clone Pikafish repository
if [ -d "$CLONE_DIR" ]; then
    echo "Step 1/4: Pikafish repository already exists, pulling latest..."
    cd "$CLONE_DIR"
    git fetch --tags
    git checkout "$PIKAFISH_TAG" 2>/dev/null || git checkout master
else
    echo "Step 1/4: Cloning Pikafish repository..."
    git clone --depth 1 --branch "$PIKAFISH_TAG" "$PIKAFISH_REPO" "$CLONE_DIR"
fi

echo ""

# Step 2: Build Pikafish
echo "Step 2/4: Building Pikafish (ARCH=$ARCH)..."
echo "This may take a few minutes..."
echo ""

cd "$CLONE_DIR/src"

# Clean any previous build
make clean 2>/dev/null || true

# Build with profile-guided optimization for best performance
# Use $(nproc) on Linux or $(sysctl -n hw.ncpu) on macOS for parallel jobs
if [ "$(uname -s)" = "Darwin" ]; then
    JOBS=$(sysctl -n hw.ncpu 2>/dev/null || echo 4)
else
    JOBS=$(nproc 2>/dev/null || echo 4)
fi

echo "Building with $JOBS parallel jobs..."
make -j"$JOBS" profile-build ARCH="$ARCH"

echo ""

# Step 3: Copy binary to engine directory
echo "Step 3/4: Copying Pikafish binary..."
if [ -f "$CLONE_DIR/src/pikafish" ]; then
    cp "$CLONE_DIR/src/pikafish" "$SCRIPT_DIR/pikafish"
    chmod +x "$SCRIPT_DIR/pikafish"
    echo "  -> Binary copied to: $SCRIPT_DIR/pikafish"
elif [ -f "$CLONE_DIR/src/pikafish.exe" ]; then
    cp "$CLONE_DIR/src/pikafish.exe" "$SCRIPT_DIR/pikafish.exe"
    echo "  -> Binary copied to: $SCRIPT_DIR/pikafish.exe"
else
    echo "ERROR: Build succeeded but binary not found!"
    exit 1
fi

echo ""

# Step 4: Copy NNUE file
echo "Step 4/4: Copying NNUE network file..."
NNUE_FILE=$(ls "$CLONE_DIR/src/"*.nnue 2>/dev/null | head -1)
if [ -n "$NNUE_FILE" ]; then
    cp "$NNUE_FILE" "$SCRIPT_DIR/"
    NNUE_NAME=$(basename "$NNUE_FILE")
    echo "  -> NNUE file copied to: $SCRIPT_DIR/$NNUE_NAME"
else
    echo "WARNING: NNUE file not found in build directory."
    echo "Downloading directly..."
    NNUE_URL="https://github.com/official-pikafish/Networks/releases/download/master-net/pikafish.nnue"
    if command -v curl &> /dev/null; then
        curl -L -o "$SCRIPT_DIR/pikafish.nnue" "$NNUE_URL"
    elif command -v wget &> /dev/null; then
        wget -O "$SCRIPT_DIR/pikafish.nnue" "$NNUE_URL"
    else
        echo "ERROR: Neither curl nor wget found. Please download pikafish.nnue manually from:"
        echo "  $NNUE_URL"
        exit 1
    fi
    echo "  -> NNUE file downloaded to: $SCRIPT_DIR/pikafish.nnue"
fi

echo ""

# Verify the installation
echo "================================================="
echo "  Verification"
echo "================================================="
echo ""

BINARY="$SCRIPT_DIR/pikafish"
if [ ! -f "$BINARY" ]; then
    BINARY="$SCRIPT_DIR/pikafish.exe"
fi

if [ -f "$BINARY" ]; then
    echo "Testing Pikafish engine..."
    # Send 'uci' command and capture output (timeout after 5 seconds)
    RESPONSE=$(echo -e "uci\nquit" | timeout 5 "$BINARY" 2>/dev/null || echo -e "uci\nquit" | gtimeout 5 "$BINARY" 2>/dev/null || echo "TIMEOUT")
    
    if echo "$RESPONSE" | grep -q "uciok"; then
        echo "  Pikafish is working correctly!"
        echo ""
        # Extract engine info
        echo "$RESPONSE" | grep "^id " | head -5
    else
        echo "  WARNING: Pikafish did not respond with 'uciok'"
        echo "  Response: $RESPONSE"
        echo "  The binary may still work - please test manually."
    fi
else
    echo "ERROR: Pikafish binary not found!"
    exit 1
fi

echo ""
echo "================================================="
echo "  Setup Complete!"
echo "================================================="
echo ""
echo "Binary:  $SCRIPT_DIR/pikafish"
echo "NNUE:    $SCRIPT_DIR/$(ls *.nnue 2>/dev/null | head -1)"
echo ""
echo "You can test it manually by running:"
echo "  echo -e 'uci\nquit' | $SCRIPT_DIR/pikafish"
echo ""
