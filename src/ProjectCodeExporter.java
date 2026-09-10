package com.israel.exporter;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.BufferedWriter;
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

    // Store checkboxes in a map for easy access
    private static Map<String, JCheckBox> extensionCheckboxes = new HashMap<>();

    // Available extensions with default selection
    private static final String[] AVAILABLE_EXTENSIONS = {
        ".java", ".ts", ".tsx", ".js", ".jsx",
        ".css", ".scss", ".sass", ".json", ".html",
        ".md", ".yml", ".yaml", ".xml", ".sql",
        ".prisma", ".env", ".properties",
        // Tibia / TFS (The Forgotten Server) related extensions
        ".cpp", ".h", ".hpp", ".c", ".lua",
        ".otbm", ".otb", ".dat", ".spr",
        ".cmake", ".toml", ".proto", ".txt",
        // MyACC / Website OT extensions
        ".php", ".tpl", ".htaccess", ".ini", ".conf",
        ".twig", ".phtml", ".less", ".sass", ".map"
    };

    // Default selected extensions (Added .md)
    private static final String[] DEFAULT_EXTENSIONS = {
        ".java", ".ts", ".tsx", ".js", ".jsx",
        ".css", ".json", ".html", ".yml", ".yaml", ".md"
    };

    // Extensions that are binary assets — never dump their raw bytes as "text"
    private static final Set<String> BINARY_EXTENSIONS = Set.of(
        ".otbm", ".otb", ".dat", ".spr", ".map"
    );

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ProjectCodeExporter::createUI);
    }

    private static void createUI() {
        JFrame frame = new JFrame("Project Code Exporter - Professional Edition");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(950, 820);
        frame.setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Input fields
        JTextField srcField = new JTextField(prefs.get("srcPath", ""));
        JTextField testField = new JTextField(prefs.get("testPath", ""));
        JTextField outputField = new JTextField(prefs.get("outputPath", ""));

        JButton srcBrowse = new JButton("Browse");
        JButton testBrowse = new JButton("Browse");
        JButton outputBrowse = new JButton("Browse");
        JButton exportButton = new JButton("Export");
        exportButton.setFont(exportButton.getFont().deriveFont(Font.BOLD, 14f));
        JButton selectAllButton = new JButton("Select All");
        JButton clearAllButton = new JButton("Clear All");

        JCheckBox structureOnlyCheck = new JCheckBox("Export structure only (no file content)");
        structureOnlyCheck.setToolTipText("Only export file paths without content");

        JProgressBar progressBar = new JProgressBar();
        JLabel statusLabel = new JLabel("Ready.");
        JLabel fileCountLabel = new JLabel("");

        // Presets panel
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
        myaccPreset.setFont(myaccPreset.getFont().deriveFont(Font.BOLD));

        presetsPanel.add(new JLabel("Presets:"));
        presetsPanel.add(javaPreset);
        presetsPanel.add(reactPreset);
        presetsPanel.add(nodePreset);
        presetsPanel.add(webPreset);
        presetsPanel.add(fullstackPreset);
        presetsPanel.add(tfsPreset);
        presetsPanel.add(myaccPreset);

        // Extensions panel with scroll
        JPanel extensionsPanel = new JPanel(new GridLayout(0, 5, 10, 5));
        extensionsPanel.setBorder(BorderFactory.createTitledBorder("File Extensions to Export"));

        // Create checkboxes for all extensions
        for (String ext : AVAILABLE_EXTENSIONS) {
            JCheckBox checkBox = new JCheckBox(ext);
            // Set default selection
            boolean isDefault = false;
            for (String defaultExt : DEFAULT_EXTENSIONS) {
                if (defaultExt.equals(ext)) {
                    isDefault = true;
                    break;
                }
            }
            checkBox.setSelected(isDefault);
            if (BINARY_EXTENSIONS.contains(ext)) {
                checkBox.setToolTipText("Arquivo binário — o conteúdo não será despejado como texto, apenas o caminho e o tamanho.");
            }
            extensionCheckboxes.put(ext, checkBox);
            extensionsPanel.add(checkBox);
        }

        JScrollPane extensionsScroll = new JScrollPane(extensionsPanel);
        extensionsScroll.setPreferredSize(new Dimension(800, 220));
        extensionsScroll.setMinimumSize(new Dimension(800, 220));
        extensionsScroll.getVerticalScrollBar().setUnitIncrement(16);

        // Custom extensions field
        JTextField customExtensionsField = new JTextField(prefs.get("customExtensions", ""));
        customExtensionsField.setToolTipText("Add custom extensions separated by commas (e.g., .myext,.custom)");

        JButton addCustomButton = new JButton("Add Custom");

        // SRC
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Source Folder:"), gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 1;
        panel.add(srcField, gbc);

        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 0;
        panel.add(srcBrowse, gbc);

        // TEST
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Test Folder:"), gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 1;
        panel.add(testField, gbc);

        gbc.gridx = 1; gbc.gridy = 3;
        panel.add(testBrowse, gbc);

        // OUTPUT
        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel("Output File (.txt):"), gbc);

        gbc.gridx = 0; gbc.gridy = 5; gbc.weightx = 1;
        panel.add(outputField, gbc);

        gbc.gridx = 1; gbc.gridy = 5;
        panel.add(outputBrowse, gbc);

        // SELECT ALL / CLEAR ALL
        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 2;
        JPanel selectionButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        selectionButtonPanel.add(selectAllButton);
        selectionButtonPanel.add(clearAllButton);
        panel.add(selectionButtonPanel, gbc);

        gbc.gridy = 7;
        panel.add(structureOnlyCheck, gbc);

        gbc.gridy = 8;
        panel.add(presetsPanel, gbc);

        gbc.gridy = 9;
        panel.add(new JLabel("Custom Extensions:"), gbc);

        gbc.gridy = 10;
        JPanel customPanel = new JPanel(new BorderLayout(5, 0));
        customPanel.add(customExtensionsField, BorderLayout.CENTER);
        customPanel.add(addCustomButton, BorderLayout.EAST);
        panel.add(customPanel, gbc);

        gbc.gridy = 11;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;
        panel.add(extensionsScroll, gbc);

        // Reset fill/weighty so the rows below don't stretch too
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weighty = 0;

        // PROGRESS
        gbc.gridy = 12;
        panel.add(progressBar, gbc);

        gbc.gridy = 13;
        panel.add(statusLabel, gbc);

        gbc.gridy = 14;
        panel.add(fileCountLabel, gbc);

        // EXPORT BUTTON — agora no final
        gbc.gridy = 15;
        gbc.insets = new Insets(15, 5, 5, 5);
        JPanel exportButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        exportButtonPanel.add(exportButton);
        panel.add(exportButtonPanel, gbc);

        mainPanel.add(panel, BorderLayout.CENTER);
        frame.add(mainPanel);
        frame.setVisible(true);

        // Browse buttons
        srcBrowse.addActionListener(e -> chooseDirectory(frame, srcField));
        testBrowse.addActionListener(e -> chooseDirectory(frame, testField));
        outputBrowse.addActionListener(e -> chooseOutputFile(frame, outputField));

        // Preset actions
        javaPreset.addActionListener(e -> setPreset("java"));
        reactPreset.addActionListener(e -> setPreset("react"));
        nodePreset.addActionListener(e -> setPreset("node"));
        webPreset.addActionListener(e -> setPreset("web"));
        fullstackPreset.addActionListener(e -> setPreset("fullstack"));
        tfsPreset.addActionListener(e -> setPreset("tfs"));
        myaccPreset.addActionListener(e -> setPreset("myacc"));

        // Select/Clear all
        selectAllButton.addActionListener(e -> {
            for (JCheckBox checkBox : extensionCheckboxes.values()) {
                checkBox.setSelected(true);
            }
        });

        clearAllButton.addActionListener(e -> {
            for (JCheckBox checkBox : extensionCheckboxes.values()) {
                checkBox.setSelected(false);
            }
        });

        // Add custom extension
        addCustomButton.addActionListener(e -> {
            String customExts = customExtensionsField.getText().trim();
            if (!customExts.isEmpty()) {
                String[] exts = customExts.split(",");
                for (String ext : exts) {
                    ext = ext.trim();
                    if (!ext.startsWith(".")) {
                        ext = "." + ext;
                    }
                    if (!extensionCheckboxes.containsKey(ext)) {
                        JCheckBox newCheckBox = new JCheckBox(ext, true);
                        extensionCheckboxes.put(ext, newCheckBox);
                        extensionsPanel.add(newCheckBox);
                        extensionsPanel.revalidate();
                        extensionsPanel.repaint();
                    } else {
                        extensionCheckboxes.get(ext).setSelected(true);
                    }
                }
                customExtensionsField.setText("");
                prefs.put("customExtensions", customExts);
            }
        });

        exportButton.addActionListener(e -> {
            boolean structureOnly = structureOnlyCheck.isSelected();
            String srcPath = srcField.getText().trim();
            String testPath = testField.getText().trim();
            String outputPath = outputField.getText().trim();

            if (srcPath.isEmpty() && testPath.isEmpty()) {
                statusLabel.setText("Fill at least source or test folder.");
                return;
            }

            if (outputPath.isEmpty()) {
                statusLabel.setText("Select an output file.");
                return;
            }

            // Get selected extensions
            List<String> selectedExtensions = new ArrayList<>();
            for (Map.Entry<String, JCheckBox> entry : extensionCheckboxes.entrySet()) {
                if (entry.getValue().isSelected()) {
                    selectedExtensions.add(entry.getKey());
                }
            }

            if (selectedExtensions.isEmpty()) {
                statusLabel.setText("Select at least one file extension to export.");
                return;
            }

            new Thread(() -> {
                try {
                    List<Path> files = collectFiles(srcPath, testPath, selectedExtensions);

                    if (files.isEmpty()) {
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("No files found with selected extensions!");
                            fileCountLabel.setText("");
                        });
                        return;
                    }

                    progressBar.setMaximum(files.size());
                    progressBar.setValue(0);

                    long totalSize = 0;
                    int skippedBinary = 0;
                    int readErrors = 0;

                    try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(outputPath))) {
                        int count = 0;

                        for (Path file : files) {
                            String fileNameLower = file.toString().toLowerCase();
                            boolean isKnownBinary = BINARY_EXTENSIONS.stream().anyMatch(fileNameLower::endsWith);

                            if (structureOnly) {
                                writer.write(file.toString());
                                writer.write("\n");
                            } else if (isKnownBinary) {
                                // Don't dump raw binary bytes as text — just record path + size
                                long size = Files.size(file);
                                writer.write("============================================\n");
                                writer.write("FILE (binary asset, content omitted): " + file.toAbsolutePath() + "\n");
                                writer.write("Size: " + size + " bytes\n");
                                writer.write("============================================\n\n");
                                totalSize += size;
                                skippedBinary++;
                            } else {
                                writer.write("============================================\n");
                                writer.write("FILE: " + file.toAbsolutePath() + "\n");
                                writer.write("============================================\n\n");

                                try {
                                    String content = Files.readString(file);
                                    writer.write(content);
                                    writer.write("\n\n\n");
                                    totalSize += content.length();
                                } catch (IOException readEx) {
                                    // File couldn't be read as text (e.g. unexpected binary content)
                                    writer.write("[Could not read file as text: " + readEx.getMessage() + "]\n\n\n");
                                    readErrors++;
                                }
                            }

                            count++;

                            final int currentCount = count;
                            final long currentTotalSize = totalSize;

                            SwingUtilities.invokeLater(() -> {
                                progressBar.setValue(currentCount);

                                fileCountLabel.setText(
                                    String.format(
                                        "Processing: %d/%d files (%.1f MB)",
                                        currentCount,
                                        files.size(),
                                        currentTotalSize / (1024.0 * 1024.0)
                                    )
                                );
                            });
                        }

                        // Save preferences
                        prefs.put("srcPath", srcPath);
                        prefs.put("testPath", testPath);
                        prefs.put("outputPath", outputPath);

                        final int finalCount = count;
                        final long finalTotalSize = totalSize;
                        final int finalSkippedBinary = skippedBinary;
                        final int finalReadErrors = readErrors;
                        SwingUtilities.invokeLater(() -> {
                            StringBuilder msg = new StringBuilder(
                                String.format("✓ Exported %d files successfully! Size: %.2f MB",
                                    finalCount, finalTotalSize / (1024.0 * 1024.0)));
                            if (finalSkippedBinary > 0) {
                                msg.append(String.format(" (%d binary assets listed only)", finalSkippedBinary));
                            }
                            if (finalReadErrors > 0) {
                                msg.append(String.format(" — %d files had read errors", finalReadErrors));
                            }
                            statusLabel.setText(msg.toString());
                            fileCountLabel.setText("");
                        });
                    }

                } catch (IOException ex) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Error during export: " + ex.getMessage());
                        fileCountLabel.setText("");
                    });
                    ex.printStackTrace();
                }
            }).start();
        });
    }

    private static void setPreset(String preset) {
        // Deselect all first
        for (JCheckBox checkBox : extensionCheckboxes.values()) {
            checkBox.setSelected(false);
        }

        switch (preset) {
            case "java":
                selectExtensions(".java", ".xml", ".properties", ".yml", ".yaml", ".md");
                break;
            case "react":
                selectExtensions(".js", ".jsx", ".ts", ".tsx", ".css", ".scss", ".json", ".html", ".md");
                break;
            case "node":
                selectExtensions(".js", ".json", ".yml", ".yaml", ".env", ".sql", ".md");
                break;
            case "web":
                selectExtensions(".html", ".css", ".js", ".json", ".xml", ".md");
                break;
            case "fullstack":
                selectExtensions(".java", ".js", ".jsx", ".ts", ".tsx", ".css", ".scss", ".json",
                    ".html", ".yml", ".yaml", ".xml", ".sql", ".properties", ".md");
                break;
            case "tfs":
                // The Forgotten Server (Tibia OT) source project: C++ core + Lua scripts + XML/SQL data.
                // Binary assets (.otbm, .otb, .dat, .spr) are intentionally left out of the default
                // preset since they're large binary files — enable them manually if you want them listed.
                selectExtensions(".cpp", ".h", ".hpp", ".c", ".lua", ".xml", ".sql",
                    ".json", ".cmake", ".toml", ".md", ".txt");
                break;
            case "myacc":
                // MyACC preset - Website for Open Tibia Server
                selectExtensions(
                    ".php", ".tpl", ".twig", ".phtml",    // PHP + Templates
                    ".html", ".css", ".less", ".sass",      // Frontend
                    ".js",                                   // JavaScript
                    ".json", ".xml", ".yml",                 // Data/Config
                    ".sql",                                  // Database
                    ".htaccess", ".ini", ".conf",            // Server/App config
                    ".md", ".txt"                            // Documentation
                );
                break;
        }
    }

    private static void selectExtensions(String... extensions) {
        for (String ext : extensions) {
            JCheckBox checkBox = extensionCheckboxes.get(ext);
            if (checkBox != null) {
                checkBox.setSelected(true);
            }
        }
    }

    private static void chooseDirectory(JFrame frame, JTextField field) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            field.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private static void chooseOutputFile(JFrame frame, JTextField field) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Text Files", "txt"));
        if (chooser.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
            String path = chooser.getSelectedFile().getAbsolutePath();
            if (!path.endsWith(".txt")) {
                path += ".txt";
            }
            field.setText(path);
        }
    }

    private static List<Path> collectFiles(String srcPath, String testPath, List<String> allowedExtensions) throws IOException {
        Stream<Path> srcStream = Stream.empty();
        Stream<Path> testStream = Stream.empty();

        if (!srcPath.isEmpty()) {
            srcStream = Files.walk(Paths.get(srcPath));
        }

        if (!testPath.isEmpty()) {
            testStream = Files.walk(Paths.get(testPath));
        }

        // Common directories to ignore (including MyACC/PHP specific ones)
        List<String> ignorePatterns = List.of(
            "node_modules", "\\dist\\", "\\build\\", "\\.git\\",
            "\\coverage\\", "\\.idea\\", "\\.vscode\\", "\\target\\",
            "\\bin\\", "\\obj\\", "\\__pycache__\\", "\\.next\\",
            "\\out\\", "\\.gradle\\", "\\venv\\", "\\env\\",
            // PHP / MyACC specific folders to ignore
            "\\vendor\\", "\\cache\\", "\\templates_c\\",
            "\\uploads\\", "\\logs\\", "\\backups\\",
            "\\sessions\\", "\\tmp\\"
        );

        return Stream.concat(srcStream, testStream)
            .filter(Files::isRegularFile)
            .filter(path -> {
                String p = path.toString().toLowerCase();
                return ignorePatterns.stream().noneMatch(p::contains);
            })
            .filter(path -> {
                String fileName = path.toString().toLowerCase();
                return allowedExtensions.stream().anyMatch(fileName::endsWith);
            })
            .sorted()
            .collect(Collectors.toList());
    }
}