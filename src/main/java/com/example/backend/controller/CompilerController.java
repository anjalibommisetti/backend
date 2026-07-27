package com.example.backend.controller;

import org.springframework.web.bind.annotation.*;
import com.example.backend.model.CodeRequest;

import java.io.*;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/compiler")
@CrossOrigin(origins = "https://compiler-two-sigma.vercel.app")
public class CompilerController {

    @PostMapping("/run")
    public String runCode(@RequestBody CodeRequest request) {
        if (request == null || request.getCode() == null || request.getCode().trim().isEmpty()) {
            return "Error: Code content is empty or null. Please provide valid Java code to execute.";
        }

        String code = request.getCode();
        String input = request.getInput();

        String className = extractClassName(code);
        String folderName = "temp_" + UUID.randomUUID();
        File folder = new File(folderName);
        if (!folder.mkdir()) {
            return "Server Error: Could not create temporary execution directory.";
        }

        try {
            File file = new File(folder, className + ".java");
            try (FileWriter writer = new FileWriter(file)) {
                writer.write(code);
            }

            // Compile
            Process compile = new ProcessBuilder("javac", className + ".java")
                    .directory(folder)
                    .redirectErrorStream(true)
                    .start();

            String compileOutput = readStream(compile.getInputStream());
            int compileExitCode = compile.waitFor();

            if (compileExitCode != 0) {
                deleteFolder(folder);
                return "Compilation Error (Exit Code: " + compileExitCode + "):\n"
                        + "--------------------------------------------------\n"
                        + (compileOutput.trim().isEmpty() ? "javac process failed without output." : compileOutput)
                        + "--------------------------------------------------";
            }

            // Run with 10 second timeout
            Process run = new ProcessBuilder("java", "-cp", ".", className)
                    .directory(folder)
                    .redirectErrorStream(true)
                    .start();

            if (input != null && !input.isEmpty()) {
                try (BufferedWriter writerInput = new BufferedWriter(new OutputStreamWriter(run.getOutputStream()))) {
                    writerInput.write(input);
                    writerInput.newLine();
                    writerInput.flush();
                }
            }

            boolean finished = run.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                run.destroyForcibly();
                deleteFolder(folder);
                return "Execution Error: Time Limit Exceeded (10.0 seconds limit exceeded)\n"
                        + "--------------------------------------------------\n"
                        + "The program ran for longer than 10 seconds and was terminated.\n"
                        + "Possible causes:\n"
                        + "1. Infinite loop (e.g. while(true), for(;;))\n"
                        + "2. Unhandled input prompt waiting for stdin\n"
                        + "3. Heavy computational bottleneck\n"
                        + "--------------------------------------------------";
            }

            int runExitCode = run.exitValue();
            String output = readStream(run.getInputStream());
            deleteFolder(folder);

            if (runExitCode != 0) {
                return "Runtime Error (Exit Code: " + runExitCode + "):\n"
                        + "--------------------------------------------------\n"
                        + (output.trim().isEmpty() ? "Program crashed with exit code " + runExitCode + " but produced no standard output/error trace." : output)
                        + "--------------------------------------------------";
            }

            return output.trim().isEmpty() ? "(No output)" : output;

        } catch (Exception e) {
            deleteFolder(folder);
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            return "Server Execution Error: " + e.getClass().getName() + "\n"
                    + "Details: " + (e.getMessage() != null ? e.getMessage() : "No message provided") + "\n"
                    + "--------------------------------------------------\n"
                    + "Stack Trace:\n" + sw.toString()
                    + "--------------------------------------------------";
        }
    }

    private String extractClassName(String code) {
        if (code == null) return "Main";
        // Check for public class first
        Pattern publicPattern = Pattern.compile("public\\s+class\\s+([A-Za-z_][A-Za-z0-9_]*)");
        Matcher publicMatcher = publicPattern.matcher(code);
        if (publicMatcher.find()) {
            return publicMatcher.group(1);
        }
        // Fallback to any top-level class
        Pattern classPattern = Pattern.compile("class\\s+([A-Za-z_][A-Za-z0-9_]*)");
        Matcher classMatcher = classPattern.matcher(code);
        if (classMatcher.find()) {
            return classMatcher.group(1);
        }
        return "Main";
    }

    private String readStream(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        StringBuilder output = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            output.append(line).append("\n");
        }
        return output.toString();
    }

    private void deleteFolder(File folder) {
        if (folder == null || !folder.exists()) return;
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) f.delete();
        }
        folder.delete();
    }
}