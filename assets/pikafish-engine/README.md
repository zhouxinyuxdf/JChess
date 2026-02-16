# Pikafish Engine Setup

This directory holds the Pikafish UCI xiangqi engine binary and NNUE neural network file used for game analysis.

## Quick Setup

```bash
chmod +x setup.sh
./setup.sh
```

The script will:
1. Clone the Pikafish repository
2. Auto-detect your CPU architecture
3. Build with profile-guided optimization
4. Copy the binary and NNUE file here
5. Verify the engine works

## Manual Architecture Selection

```bash
# macOS Apple Silicon (M1/M2/M3)
./setup.sh apple-silicon

# Linux x86-64 with BMI2 (most modern Intel/AMD)
./setup.sh x86-64-bmi2

# Linux x86-64 with AVX2
./setup.sh x86-64-avx2

# Linux x86-64 basic (most compatible)
./setup.sh x86-64

# Linux ARM64
./setup.sh armv8-dotprod
```

## Requirements

- **git** - To clone the Pikafish source code
- **C++ compiler** - `g++` or `clang++`
- **make** - GNU make

On macOS, install Xcode Command Line Tools:
```bash
xcode-select --install
```

On Ubuntu/Debian Linux:
```bash
sudo apt install build-essential git
```

## Files After Setup

```
engine/
├── setup.sh          # This setup script
├── pikafish          # Engine binary (built locally)
├── pikafish.nnue     # Neural network file
├── Pikafish/         # Source repository (can be deleted after build)
├── .gitignore        # Ignores binary files
└── README.md         # This file
```

## Testing

```bash
echo -e "uci\nquit" | ./pikafish
```

Expected output should include `id name Pikafish ...` and `uciok`.

## Deployment Notes

For deployment on Linux servers (e.g., Railway), the build process should be automated in the deployment pipeline. The setup script auto-detects the server architecture.

## Resources

- [Pikafish GitHub](https://github.com/official-pikafish/Pikafish)
- [UCI Protocol Documentation](https://github.com/official-pikafish/Pikafish/wiki/UCI-&-Commands)
- [Pikafish NNUE Networks](https://github.com/official-pikafish/Networks/releases)
