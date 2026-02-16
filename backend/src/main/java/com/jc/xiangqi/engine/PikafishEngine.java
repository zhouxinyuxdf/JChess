package com.jc.xiangqi.engine;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class PikafishEngine {

    @Value("${engine.pikafish.path:./pikafish}")
    private String enginePath;

    @Value("${engine.pikafish.threads:4}")
    private int threads;

    @Value("${engine.pikafish.hash:256}")
    private int hashSize;

    private Process engineProcess;
    private BufferedReader engineReader;
    private BufferedWriter engineWriter;
    private boolean isReady = false;
    private final Object lock = new Object();
    
    // Track current engine settings
    private int currentThreads = 0;
    private int currentHash = 0;
    private boolean currentShowWDL = false;
    
    private static final Pattern INFO_PATTERN = Pattern.compile(
        "info.*depth (\\d+).*score (cp|mate) (-?\\d+).*nodes (\\d+).*nps (\\d+).*time (\\d+).*pv (.+)"
    );
    
    private static final Pattern BESTMOVE_PATTERN = Pattern.compile("bestmove (\\w+)");
    private static final Pattern WDL_PATTERN = Pattern.compile("wdl (\\d+) (\\d+) (\\d+)");

    @PostConstruct
    public void init() {
        try {
            startEngine();
        } catch (Exception e) {
            log.error("Failed to initialize Pikafish engine: {}", e.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        stopEngine();
    }

    private void startEngine() throws IOException {
        File engineFile = new File(enginePath);
        if (!engineFile.exists()) {
            log.warn("Pikafish engine not found at: {}", enginePath);
            return;
        }

        ProcessBuilder pb = new ProcessBuilder(enginePath);
        pb.redirectErrorStream(true);
        engineProcess = pb.start();
        
        engineReader = new BufferedReader(new InputStreamReader(engineProcess.getInputStream()));
        engineWriter = new BufferedWriter(new OutputStreamWriter(engineProcess.getOutputStream()));

        // Initialize UCI
        sendCommand("uci");
        waitForResponse("uciok", 10000);

        // Set options
        sendCommand("setoption name Threads value " + threads);
        sendCommand("setoption name Hash value " + hashSize);
        sendCommand("setoption name MultiPV value 3");
        
        // Initialize tracked settings
        currentThreads = threads;
        currentHash = hashSize;
        currentShowWDL = false;

        // Check if ready
        sendCommand("isready");
        if (waitForResponse("readyok", 10000)) {
            isReady = true;
            log.info("Pikafish engine initialized successfully");
        }
    }

    private void stopEngine() {
        if (engineProcess != null && engineProcess.isAlive()) {
            try {
                sendCommand("quit");
                engineProcess.waitFor(2, TimeUnit.SECONDS);
            } catch (Exception e) {
                log.error("Error stopping engine: {}", e.getMessage());
            } finally {
                engineProcess.destroyForcibly();
            }
        }
        
        try {
            if (engineReader != null) engineReader.close();
            if (engineWriter != null) engineWriter.close();
        } catch (IOException e) {
            log.error("Error closing engine streams: {}", e.getMessage());
        }
        
        isReady = false;
    }

    public boolean isAvailable() {
        return isReady && engineProcess != null && engineProcess.isAlive();
    }

    public AnalysisResult analyze(String fen, int depth, int multiPv, EngineOptions options) throws InterruptedException {
        if (!isAvailable()) {
            throw new IllegalStateException("Engine is not available");
        }

        synchronized (lock) {
            List<EngineAnalysis> analyses = new ArrayList<>();
            String bestMove = null;

            try {
                // Apply engine options if provided and changed
                if (options != null) {
                    applyEngineOptions(options);
                }
                
                // Set position
                sendCommand("position fen " + fen);
                
                // Set MultiPV if different from default
                if (multiPv != 3) {
                    sendCommand("setoption name MultiPV value " + multiPv);
                }
                
                // Start analysis
                sendCommand("go depth " + depth);

                // Read analysis output
                String line;
                Map<Integer, EngineAnalysis> pvMap = new HashMap<>();
                
                while ((line = engineReader.readLine()) != null) {
                    if (line.startsWith("info")) {
                        EngineAnalysis analysis = parseInfoLine(line);
                        if (analysis != null) {
                            // Extract multipv number
                            int pvNum = extractMultiPv(line);
                            pvMap.put(pvNum, analysis);
                        }
                    } else if (line.startsWith("bestmove")) {
                        Matcher m = BESTMOVE_PATTERN.matcher(line);
                        if (m.find()) {
                            bestMove = m.group(1);
                        }
                        break;
                    }
                }

                // Convert map to sorted list
                analyses = new ArrayList<>(pvMap.values());
                analyses.sort((a, b) -> b.getScore() - a.getScore());

                return AnalysisResult.builder()
                        .positionFen(fen)
                        .lines(analyses)
                        .bestMove(bestMove)
                        .completed(true)
                        .build();

            } catch (IOException e) {
                log.error("Error during analysis: {}", e.getMessage());
                throw new RuntimeException("Analysis failed: " + e.getMessage());
            }
        }
    }

    public void stopAnalysis() {
        if (isAvailable()) {
            try {
                sendCommand("stop");
            } catch (IOException e) {
                log.error("Error stopping analysis: {}", e.getMessage());
            }
        }
    }

    /**
     * Analyze position with a time limit (for human vs engine mode)
     * @param fen The FEN position to analyze
     * @param thinkTimeMs Time limit in milliseconds
     * @return Analysis result with best move
     */
    public AnalysisResult analyzeWithTime(String fen, int thinkTimeMs) throws InterruptedException {
        if (!isAvailable()) {
            throw new IllegalStateException("Engine is not available");
        }

        synchronized (lock) {
            List<EngineAnalysis> analyses = new ArrayList<>();
            String bestMove = null;
            EngineAnalysis latestAnalysis = null;

            try {
                // Set position
                sendCommand("position fen " + fen);
                
                // Set MultiPV to 1 for playing (we only need the best move)
                sendCommand("setoption name MultiPV value 1");
                
                // Start analysis with time limit
                sendCommand("go movetime " + thinkTimeMs);

                // Read analysis output
                String line;
                
                while ((line = engineReader.readLine()) != null) {
                    if (line.startsWith("info") && line.contains("pv")) {
                        EngineAnalysis analysis = parseInfoLine(line);
                        if (analysis != null) {
                            latestAnalysis = analysis;
                        }
                    } else if (line.startsWith("bestmove")) {
                        Matcher m = BESTMOVE_PATTERN.matcher(line);
                        if (m.find()) {
                            bestMove = m.group(1);
                        }
                        break;
                    }
                }

                if (latestAnalysis != null) {
                    analyses.add(latestAnalysis);
                }

                // Reset MultiPV to default
                sendCommand("setoption name MultiPV value 3");

                return AnalysisResult.builder()
                        .positionFen(fen)
                        .lines(analyses)
                        .bestMove(bestMove)
                        .completed(true)
                        .score(latestAnalysis != null ? latestAnalysis.getScore() : null)
                        .scoreType(latestAnalysis != null ? latestAnalysis.getScoreType() : null)
                        .build();

            } catch (IOException e) {
                log.error("Error during time-limited analysis: {}", e.getMessage());
                throw new RuntimeException("Analysis failed: " + e.getMessage());
            }
        }
    }

    /**
     * Apply engine options if they differ from current settings
     */
    private void applyEngineOptions(EngineOptions options) throws IOException {
        if (options.getThreads() != null && options.getThreads() != currentThreads) {
            sendCommand("setoption name Threads value " + options.getThreads());
            currentThreads = options.getThreads();
            log.debug("Updated Threads to: {}", currentThreads);
        }
        
        if (options.getHash() != null && options.getHash() != currentHash) {
            sendCommand("setoption name Hash value " + options.getHash());
            currentHash = options.getHash();
            log.debug("Updated Hash to: {}", currentHash);
        }
        
        if (options.getShowWDL() != null && options.getShowWDL() != currentShowWDL) {
            sendCommand("setoption name UCI_ShowWDL value " + (options.getShowWDL() ? "true" : "false"));
            currentShowWDL = options.getShowWDL();
            log.debug("Updated UCI_ShowWDL to: {}", currentShowWDL);
        }
        
        if (options.getPonder() != null) {
            sendCommand("setoption name Ponder value " + (options.getPonder() ? "true" : "false"));
            log.debug("Set Ponder to: {}", options.getPonder());
        }
        
        if (options.getMoveOverhead() != null) {
            sendCommand("setoption name Move Overhead value " + options.getMoveOverhead());
            log.debug("Set Move Overhead to: {}", options.getMoveOverhead());
        }
    }

    /**
     * Clear the engine's hash table
     */
    public void clearHash() {
        if (isAvailable()) {
            try {
                sendCommand("setoption name Clear Hash");
                log.info("Hash table cleared");
            } catch (IOException e) {
                log.error("Error clearing hash: {}", e.getMessage());
            }
        }
    }

    private void sendCommand(String command) throws IOException {
        if (engineWriter != null) {
            log.debug("Sending to engine: {}", command);
            engineWriter.write(command);
            engineWriter.newLine();
            engineWriter.flush();
        }
    }

    private boolean waitForResponse(String expected, long timeoutMs) {
        long startTime = System.currentTimeMillis();
        try {
            while (System.currentTimeMillis() - startTime < timeoutMs) {
                if (engineReader.ready()) {
                    String line = engineReader.readLine();
                    log.debug("Engine response: {}", line);
                    if (line != null && line.contains(expected)) {
                        return true;
                    }
                }
                Thread.sleep(10);
            }
        } catch (Exception e) {
            log.error("Error waiting for response: {}", e.getMessage());
        }
        return false;
    }

    private EngineAnalysis parseInfoLine(String line) {
        Matcher m = INFO_PATTERN.matcher(line);
        if (m.find()) {
            EngineAnalysis analysis = new EngineAnalysis();
            analysis.setDepth(Integer.parseInt(m.group(1)));
            analysis.setScoreType(m.group(2));
            analysis.setScore(Integer.parseInt(m.group(3)));
            analysis.setNodes(Long.parseLong(m.group(4)));
            analysis.setNps(Long.parseLong(m.group(5)));
            analysis.setTime(Long.parseLong(m.group(6)));
            analysis.setPv(Arrays.asList(m.group(7).trim().split("\\s+")));
            Matcher wdlMatcher = WDL_PATTERN.matcher(line);
            if (wdlMatcher.find()) {
                analysis.setWdlWin(Integer.parseInt(wdlMatcher.group(1)));
                analysis.setWdlDraw(Integer.parseInt(wdlMatcher.group(2)));
                analysis.setWdlLoss(Integer.parseInt(wdlMatcher.group(3)));
            }
            return analysis;
        }
        return null;
    }

    private int extractMultiPv(String line) {
        Pattern pvPattern = Pattern.compile("multipv (\\d+)");
        Matcher m = pvPattern.matcher(line);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return 1;
    }
}
