package com.israel.exporter;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ProjectCodeExporter {

    private static final Preferences prefs =
        Preferences.userNodeForPackage(ProjectCodeExporter.class);

    private static Map<String, JCheckBox> extensionCheckboxes = new HashMap<>();

    private static final String[] AVAILABLE_EXTENSIONS = {
        ".java", ".ts", ".tsx", ".js", ".jsx",
        ".css", ".scss", ".sass", ".json", ".html",
        ".md", ".yml", ".yaml", ".xml", ".sql",
        ".prisma", ".env", ".properties",
        // Tibia / TFS
        ".cpp", ".h", ".hpp", ".c", ".lua",
        ".otbm", ".otb", ".dat", ".spr",
        ".cmake", ".toml", ".proto", ".txt",
        // MyACC / PHP Website
        ".php", ".tpl", ".htaccess", ".ini", ".conf",
        ".twig", ".phtml", ".less", ".sass", ".map"
    };

    private static final String[] DEFAULT_EXTENSIONS = {
        ".java", ".ts", ".tsx", ".js", ".jsx",
        ".css", ".json", ".html", ".yml", ".yaml", ".md"
    };

    private static final Set<String> BINARY_EXTENSIONS = Set.of(
        ".otbm", ".otb", ".dat", ".spr", ".map"
    );

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ProjectCodeExporter::createUI);
    }

    private static void createUI() {
        JFrame frame = new JFrame("AI Repository Bridge - Dual Path Workspace Sync");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(950, 850);
        frame.setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField scanField = new JTextField(prefs.get("scanPath", ""));
        JButton scanBrowse = new JButton("Browse Scan");

        JTextField workspaceField = new JTextField(prefs.get("workspaceRoot", ""));
        JButton workspaceBrowse = new JButton("Browse Workspace");

        JButton exportButton = new JButton("1. Export (ai_prompt.txt)");
        exportButton.setFont(exportButton.getFont().deriveFont(Font.BOLD, 13f));
        exportButton.setBackground(new Color(70, 130, 180));
        exportButton.setForeground(Color.WHITE);

        JButton applyAiButton = new JButton("2. Apply (ai_response.txt)");
        applyAiButton.setFont(applyAiButton.getFont().deriveFont(Font.BOLD, 13f));
        applyAiButton.setBackground(new Color(46, 139, 87));
        applyAiButton.setForeground(Color.WHITE);

        JButton selectAllButton = new JButton("Select All");
        JButton clearAllButton = new JButton("Clear All");

        JCheckBox structureOnlyCheck = new JCheckBox("Export structure only (no file content)");

        JProgressBar progressBar = new JProgressBar();
        JLabel statusLabel = new JLabel("Ready. Configure workspace and scan paths, then click Export.");
        JLabel fileCountLabel = new JLabel("");

        JPanel presetsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton javaPreset = new JButton("Java");
        JButton reactPreset = new JButton("React");
        JButton nodePreset = new JButton("Node.js");
        JButton fullstackPreset = new JButton("Fullstack");
        JButton webPreset = new JButton("Web");
        JButton tfsPreset = new JButton("TFS (Tibia)");
        JButton myaccPreset = new JButton("MyACC");
        myaccPreset.setBackground(new Color(70, 130, 180));
        myaccPreset.setForeground(Color.WHITE);

        presetsPanel.add(new JLabel("Presets:"));
        presetsPanel.add(javaPreset);
        presetsPanel.add(reactPreset);
        presetsPanel.add(nodePreset);
        presetsPanel.add(webPreset);
        presetsPanel.add(fullstackPreset);
        presetsPanel.add(tfsPreset);
        presetsPanel.add(myaccPreset);

        JPanel extensionsPanel = new JPanel(new GridLayout(0, 5, 10, 5));
        extensionsPanel.setBorder(BorderFactory.createTitledBorder("File Extensions to Export"));

        for (String ext : AVAILABLE_EXTENSIONS) {
            JCheckBox checkBox = new JCheckBox(ext);
            boolean isDefault = false;
            for (String defaultExt : DEFAULT_EXTENSIONS) {
                if (defaultExt.equals(ext)) {
                    isDefault = true;
                    break;
                }
            }
            checkBox.setSelected(isDefault);
            extensionCheckboxes.put(ext, checkBox);
            extensionsPanel.add(checkBox);
        }

        JScrollPane extensionsScroll = new JScrollPane(extensionsPanel);
        extensionsScroll.setPreferredSize(new Dimension(800, 180));
        extensionsScroll.getVerticalScrollBar().setUnitIncrement(16);

        JTextField customExtensionsField = new JTextField(prefs.get("customExtensions", ""));
        JButton addCustomButton = new JButton("Add Custom");

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row++;
        panel.add(new JLabel("Scan Directory (Specific folder or full project to read from):"), gbc);

        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 1;
        panel.add(scanField, gbc);
        gbc.gridx = 1; gbc.gridy = row++; gbc.weightx = 0;
        panel.add(scanBrowse, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        panel.add(new JLabel("Workspace Root (Where ai_prompt.txt/ai_response.txt live & base for relative paths):"), gbc);

        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 1;
        panel.add(workspaceField, gbc);
        gbc.gridx = 1; gbc.gridy = row++; gbc.weightx = 0;
        panel.add(workspaceBrowse, gbc);

        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        JPanel selectionButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        selectionButtonPanel.add(selectAllButton);
        selectionButtonPanel.add(clearAllButton);
        panel.add(selectionButtonPanel, gbc);

        gbc.gridy = row++;
        panel.add(structureOnlyCheck, gbc);

        gbc.gridy = row++;
        panel.add(presetsPanel, gbc);

        gbc.gridy = row++;
        panel.add(new JLabel("Custom Extensions:"), gbc);

        gbc.gridy = row++;
        JPanel customPanel = new JPanel(new BorderLayout(5, 0));
        customPanel.add(customExtensionsField, BorderLayout.CENTER);
        customPanel.add(addCustomButton, BorderLayout.EAST);
        panel.add(customPanel, gbc);

        gbc.gridy = row++;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;
        panel.add(extensionsScroll, gbc);

        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weighty = 0;

        gbc.gridy = row++;
        panel.add(progressBar, gbc);

        gbc.gridy = row++;
        panel.add(statusLabel, gbc);

        gbc.gridy = row++;
        panel.add(fileCountLabel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(15, 5, 5, 5);
        JPanel actionButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        actionButtonPanel.add(exportButton);
        actionButtonPanel.add(applyAiButton);
        panel.add(actionButtonPanel, gbc);

        mainPanel.add(panel, BorderLayout.CENTER);
        frame.add(mainPanel);
        frame.setVisible(true);

        scanBrowse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                scanField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        workspaceBrowse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                workspaceField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        javaPreset.addActionListener(e -> setPreset("java"));
        reactPreset.addActionListener(e -> setPreset("react"));
        nodePreset.addActionListener(e -> setPreset("node"));
        webPreset.addActionListener(e -> setPreset("web"));
        fullstackPreset.addActionListener(e -> setPreset("fullstack"));
        tfsPreset.addActionListener(e -> setPreset("tfs"));
        myaccPreset.addActionListener(e -> setPreset("myacc"));

        selectAllButton.addActionListener(e -> extensionCheckboxes.values().forEach(cb -> cb.setSelected(true)));
        clearAllButton.addActionListener(e -> extensionCheckboxes.values().forEach(cb -> cb.setSelected(false)));

        exportButton.addActionListener(e -> {
            String workspacePathStr = workspaceField.getText().trim();
            String scanPathStr = scanField.getText().trim();

            if (workspacePathStr.isEmpty()) {
                statusLabel.setText("Please specify the Workspace Root folder!");
                return;
            }

            // Variável efetivamente final para uso seguro dentro da Thread/Lambda
            final String effectiveScanPathStr = scanPathStr.isEmpty() ? workspacePathStr : scanPathStr;

            Path workspacePath = Paths.get(workspacePathStr);
            Path scanPath = Paths.get(effectiveScanPathStr);
            Path outputFile = workspacePath.resolve("ai_prompt.txt");

            List<String> selectedExtensions = new ArrayList<>();
            for (Map.Entry<String, JCheckBox> entry : extensionCheckboxes.entrySet()) {
                if (entry.getValue().isSelected()) {
                    selectedExtensions.add(entry.getKey());
                }
            }

            if (selectedExtensions.isEmpty()) {
                statusLabel.setText("Select at least one file extension.");
                return;
            }

            new Thread(() -> {
                try {
                    List<Path> files = collectFiles(scanPath, selectedExtensions);

                    if (files.isEmpty()) {
                        SwingUtilities.invokeLater(() -> statusLabel.setText("No files found in the scan directory with selected extensions."));
                        return;
                    }

                    progressBar.setMaximum(files.size());
                    progressBar.setValue(0);

                    long totalSize = 0;
                    try (BufferedWriter writer = Files.newBufferedWriter(outputFile)) {
                        int count = 0;

                        for (Path file : files) {
                            Path relativePath = workspacePath.relativize(file);
                            boolean isBinary = BINARY_EXTENSIONS.stream().anyMatch(file.toString().toLowerCase()::endsWith);

                            if (structureOnlyCheck.isSelected()) {
                                writer.write(relativePath.toString() + "\n");
                            } else if (isBinary) {
                                writer.write("============================================\n");
                                writer.write("FILE: " + relativePath + " (binary asset)\n");
                                writer.write("============================================\n\n");
                            } else {
                                writer.write("============================================\n");
                                writer.write("FILE: " + relativePath + "\n");
                                writer.write("============================================\n\n");

                                String content = Files.readString(file);
                                writer.write(content);
                                writer.write("\n\n\n");
                                totalSize += content.length();
                            }

                            count++;
                            final int currentCount = count;
                            SwingUtilities.invokeLater(() -> {
                                progressBar.setValue(currentCount);
                                fileCountLabel.setText(String.format("Exporting: %d/%d files", currentCount, files.size()));
                            });
                        }
                    }

                    prefs.put("scanPath", scanPathStr);
                    prefs.put("workspaceRoot", workspacePathStr);

                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("✓ Successfully generated: " + outputFile.toAbsolutePath());
                        fileCountLabel.setText("");
                        JOptionPane.showMessageDialog(frame, 
                            "File 'ai_prompt.txt' generated at workspace root!\nPaste its content here in the chat.", 
                            "Export Completed", JOptionPane.INFORMATION_MESSAGE);
                    });

                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> statusLabel.setText("Error: " + ex.getMessage()));
                    ex.printStackTrace();
                }
            }).start();
        });

        applyAiButton.addActionListener(e -> {
            String workspacePathStr = workspaceField.getText().trim();
            if (workspacePathStr.isEmpty()) {
                statusLabel.setText("Please specify the Workspace Root folder!");
                return;
            }

            Path workspacePath = Paths.get(workspacePathStr);
            Path responseFile = workspacePath.resolve("ai_response.txt");

            if (!Files.exists(responseFile)) {
                JOptionPane.showMessageDialog(frame,
                    "The file 'ai_response.txt' was not found in the workspace root!\nSave the AI response with this exact name at the workspace root.",
                    "File Not Found", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                List<String> lines = Files.readAllLines(responseFile);
                String currentFilePath = null;
                StringBuilder currentContent = new StringBuilder();
                int updatedFilesCount = 0;

                for (String line : lines) {
                    if (line.startsWith("FILE: ")) {
                        if (currentFilePath != null) {
                            salvarArquivoNoWorkspace(workspacePath, currentFilePath, currentContent.toString());
                            updatedFilesCount++;
                            currentContent.setLength(0);
                        }
                        currentFilePath = line.substring(6).trim();
                    } else if (line.startsWith("============================================")) {
                        continue;
                    } else {
                        if (currentFilePath != null) {
                            currentContent.append(line).append("\n");
                        }
                    }
                }

                if (currentFilePath != null) {
                    salvarArquivoNoWorkspace(workspacePath, currentFilePath, currentContent.toString());
                    updatedFilesCount++;
                }

                JOptionPane.showMessageDialog(frame,
                    "Success! " + updatedFilesCount + " file(s) updated in the project from 'ai_response.txt'.",
                    "Changes Applied", JOptionPane.INFORMATION_MESSAGE);
                statusLabel.setText("✓ " + updatedFilesCount + " files applied automatically.");

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame,
                    "Error processing response: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        });
    }

    private static void salvarArquivoNoWorkspace(Path workspacePath, String relativePathStr, String content) throws IOException {
        Path targetPath = workspacePath.resolve(relativePathStr);
        
        if (targetPath.getParent() != null) {
            Files.createDirectories(targetPath.getParent());
        }

        Files.writeString(targetPath, content.trim() + "\n");
        System.out.println("Updated at workspace: " + relativePathStr);
    }

    private static List<Path> collectFiles(Path scanPath, List<String> allowedExtensions) throws IOException {
        List<String> ignorePatterns = List.of(
            "node_modules", "dist", "build", ".git",
            "coverage", ".idea", ".vscode", "target",
            "bin", "obj", "__pycache__", ".next",
            "out", ".gradle", "venv", "env",
            "vendor", "cache", "templates_c",
            "uploads", "logs", "backups", "sessions", "tmp"
        );

        try (Stream<Path> stream = Files.walk(scanPath)) {
            return stream
                .filter(Files::isRegularFile)
                .filter(path -> {
                    String p = path.toString().toLowerCase();
                    return ignorePatterns.stream().noneMatch(ignore -> p.contains(File.separator + ignore + File.separator) || p.contains("\\" + ignore + "\\") || p.contains("/" + ignore + "/"));
                })
                .filter(path -> {
                    String fileName = path.toString().toLowerCase();
                    return allowedExtensions.stream().anyMatch(fileName::endsWith);
                })
                .sorted()
                .collect(Collectors.toList());
        }
    }

    private static void setPreset(String preset) {
        extensionCheckboxes.values().forEach(cb -> cb.setSelected(false));
        switch (preset) {
            case "java": selectExtensions(".java", ".xml", ".properties", ".yml", ".yaml", ".md"); break;
            case "react": selectExtensions(".js", ".jsx", ".ts", ".tsx", ".css", ".scss", ".json", ".html", ".md"); break;
            case "node": selectExtensions(".js", ".json", ".yml", ".yaml", ".env", ".sql", ".md"); break;
            case "web": selectExtensions(".html", ".css", ".js", ".json", ".xml", ".md"); break;
            case "fullstack": selectExtensions(".java", ".js", ".jsx", ".ts", ".tsx", ".css", ".scss", ".json", ".html", ".yml", ".yaml", ".xml", ".sql", ".properties", ".md"); break;
            case "tfs": selectExtensions(".cpp", ".h", ".hpp", ".c", ".lua", ".xml", ".sql", ".json", ".cmake", ".toml", ".md", ".txt"); break;
            case "myacc": selectExtensions(".php", ".tpl", ".twig", ".phtml", ".html", ".css", ".less", ".sass", ".js", ".json", ".xml", ".yml", ".sql", ".htaccess", ".ini", ".conf", ".md", ".txt"); break;
        }
    }

    private static void selectExtensions(String... extensions) {
        for (String ext : extensions) {
            JCheckBox cb = extensionCheckboxes.get(ext);
            if (cb != null) cb.setSelected(true);
        }
    }
}