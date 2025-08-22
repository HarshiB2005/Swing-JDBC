package com.example;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.TreeSet;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

public class SwingDatabaseConnectivity extends JFrame {
    private JComboBox<String> tableSelector, collectionSelector;
    private JTextArea resultArea;
    private JButton displayButton, insertButton, deleteButton, selectColumnsButton;
    private Connection connection;
    private List<String> columnNames;           // all columns
    private List<String> columnNamesWithoutId;  // all columns except primary key
    private List<String> selectedColumns;       // currently selected columns to display
    private String primaryKeyColumn = null;     // detected dynamically per table

    public SwingDatabaseConnectivity() {
        setTitle("Enhanced Database Connectivity");
        setSize(850, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new FlowLayout(FlowLayout.CENTER, 20, 20));
        getContentPane().setBackground(new Color(255, 228, 225));

        Font font = new Font("Arial", Font.PLAIN, 16);

        tableSelector = new JComboBox<>(new String[]{"Employee", "Product"});
        tableSelector.setFont(font);

        collectionSelector = new JComboBox<>(new String[]{
                "ArrayList", "LinkedList", "HashSet", "TreeSet (Ascending)", "TreeSet (Descending)"
        });
        collectionSelector.setFont(font);

        displayButton = new JButton("Display Data");
        displayButton.setFont(new Font("Arial", Font.BOLD, 18));
        displayButton.setBackground(new Color(70, 130, 180));
        displayButton.setForeground(Color.WHITE);

        insertButton = new JButton("Insert Data");
        insertButton.setFont(new Font("Arial", Font.BOLD, 18));
        insertButton.setBackground(new Color(34, 139, 34));
        insertButton.setForeground(Color.WHITE);

        deleteButton = new JButton("Delete Data");
        deleteButton.setFont(new Font("Arial", Font.BOLD, 18));
        deleteButton.setBackground(new Color(178, 34, 34));
        deleteButton.setForeground(Color.WHITE);

        selectColumnsButton = new JButton("Select Columns");
        selectColumnsButton.setFont(new Font("Arial", Font.BOLD, 16));
        selectColumnsButton.setBackground(new Color(105, 105, 105));
        selectColumnsButton.setForeground(Color.WHITE);

        resultArea = new JTextArea(12, 45);
        resultArea.setFont(new Font("Arial", Font.PLAIN, 18));
        resultArea.setBackground(new Color(211, 211, 211));
        resultArea.setEditable(false);

        JLabel tableLabel = new JLabel("Select Table:");
        tableLabel.setFont(new Font("Arial", Font.PLAIN, 20));

        JLabel collectionLabel = new JLabel("Select Collection:");
        collectionLabel.setFont(new Font("Arial", Font.PLAIN, 20));

        add(tableLabel);
        add(tableSelector);
        add(selectColumnsButton);
        add(collectionLabel);
        add(collectionSelector);
        add(displayButton);
        add(insertButton);
        add(deleteButton);
        add(new JScrollPane(resultArea));

        displayButton.addActionListener(e -> displayData());
        insertButton.addActionListener(e -> insertData());
        deleteButton.addActionListener(e -> deleteData());
        selectColumnsButton.addActionListener(e -> selectColumnsDialog());
        tableSelector.addActionListener(e -> {
            fetchTableColumns();
            // Select all columns by default except primary key
            selectedColumns = new ArrayList<>(columnNamesWithoutId);
            displayData();
        });

        columnNames = new ArrayList<>();
        columnNamesWithoutId = new ArrayList<>();
        selectedColumns = new ArrayList<>();

        connectToDatabase();
        fetchTableColumns();
        selectedColumns = new ArrayList<>(columnNamesWithoutId); // default select all except id
        displayData();
    }

    private void connectToDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/jdbc", "root", "harshitha@123"
            );
        } catch (Exception e) {
            e.printStackTrace();
            resultArea.setText("Failed to connect to database.");
        }
    }

    private void fetchTableColumns() {
        columnNames.clear();
        columnNamesWithoutId.clear();
        primaryKeyColumn = null;

        String table = (String) tableSelector.getSelectedItem();
        try (Statement stmt = connection.createStatement()) {
            // Fetch columns metadata
            ResultSet rs = stmt.executeQuery("SELECT * FROM " + table + " LIMIT 1");
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            // Detect primary key column via DatabaseMetaData
            DatabaseMetaData dbMeta = connection.getMetaData();
            try (ResultSet pkRs = dbMeta.getPrimaryKeys(null, null, table)) {
                if (pkRs.next()) {
                    primaryKeyColumn = pkRs.getString("COLUMN_NAME");
                }
            }

            for (int i = 1; i <= columnCount; i++) {
                String colName = metaData.getColumnName(i);
                columnNames.add(colName);
                if (!colName.equalsIgnoreCase(primaryKeyColumn)) {
                    columnNamesWithoutId.add(colName);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void selectColumnsDialog() {
        if (columnNamesWithoutId.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No columns found to select.");
            return;
        }

        JPanel panel = new JPanel(new GridLayout(columnNamesWithoutId.size(), 1));
        List<JCheckBox> checkBoxes = new ArrayList<>();

        for (String col : columnNamesWithoutId) {
            JCheckBox checkBox = new JCheckBox(col);
            checkBox.setSelected(selectedColumns.contains(col));
            panel.add(checkBox);
            checkBoxes.add(checkBox);
        }

        int result = JOptionPane.showConfirmDialog(this, panel,
                "Select columns to display", JOptionPane.OK_CANCEL_OPTION);

        if (result == JOptionPane.OK_OPTION) {
            selectedColumns.clear();
            for (JCheckBox cb : checkBoxes) {
                if (cb.isSelected()) {
                    selectedColumns.add(cb.getText());
                }
            }
            if (selectedColumns.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Select at least one column.");
                selectedColumns = new ArrayList<>(columnNamesWithoutId);
            }
            displayData();
        }
    }

    private void insertData() {
        String table = (String) tableSelector.getSelectedItem();
        if (columnNamesWithoutId.isEmpty()) {
            resultArea.setText("Unable to fetch table metadata.");
            return;
        }

        JPanel panel = new JPanel(new GridLayout(columnNamesWithoutId.size(), 2, 10, 10));
        List<JTextArea> inputFields = new ArrayList<>();

        for (String col : columnNamesWithoutId) {
            panel.add(new JLabel(col + ":"));
            JTextArea input = new JTextArea(1, 15);
            panel.add(input);
            inputFields.add(input);
        }

        int result = JOptionPane.showConfirmDialog(this, panel,
                "Enter Values", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            List<String> values = new ArrayList<>();
            for (JTextArea input : inputFields) {
                String value = input.getText().trim();
                if (value.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "All fields are required.");
                    return;
                }
                values.add(value.replace("'", "\\'"));
            }

            String columnsStr = String.join(", ", columnNamesWithoutId);
            String valuesStr = "'" + String.join("', '", values) + "'";

            String query = String.format("INSERT INTO %s (%s) VALUES (%s)", table, columnsStr, valuesStr);

            try (Statement stmt = connection.createStatement()) {
                int inserted = stmt.executeUpdate(query);
                if (inserted > 0) {
                    resultArea.setText("Data inserted successfully.\n");
                    fetchTableColumns();
                    displayData();
                } else {
                    resultArea.setText("Insertion failed.");
                }
            } catch (SQLException e) {
                e.printStackTrace();
                resultArea.setText("Error inserting data: " + e.getMessage());
            }
        }
    }

    private void deleteData() {
        String table = (String) tableSelector.getSelectedItem();
        if (primaryKeyColumn == null) {
            JOptionPane.showMessageDialog(this, "Primary key column not found for the selected table.");
            return;
        }

        String idToDelete = JOptionPane.showInputDialog(this,
                "Enter " + primaryKeyColumn + " of record to delete:", "Delete Data",
                JOptionPane.PLAIN_MESSAGE);

        if (idToDelete == null || idToDelete.trim().isEmpty()) {
            return;
        }

        idToDelete = idToDelete.trim().replace("'", "\\'");

        String query = String.format("DELETE FROM %s WHERE %s = '%s'", table, primaryKeyColumn, idToDelete);

        try (Statement stmt = connection.createStatement()) {
            int deleted = stmt.executeUpdate(query);
            if (deleted > 0) {
                resultArea.setText("Record with " + primaryKeyColumn + " = " + idToDelete + " deleted successfully.\n");
                displayData();
            } else {
                resultArea.setText("No record found with " + primaryKeyColumn + " = " + idToDelete + ".");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            resultArea.setText("Error deleting data: " + e.getMessage());
        }
    }

    private void displayData() {
        String table = (String) tableSelector.getSelectedItem();
        String collectionType = (String) collectionSelector.getSelectedItem();

        try (Statement stmt = connection.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT * FROM " + table);
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            StringBuilder header = new StringBuilder();
            List<Integer> includedColumns = new ArrayList<>();

            // Only display selected columns (excluding primary key)
            for (int i = 1; i <= columnCount; i++) {
                String col = metaData.getColumnName(i);
                if (!col.equalsIgnoreCase(primaryKeyColumn) && selectedColumns.contains(col)) {
                    header.append(col).append("\t");
                    includedColumns.add(i);
                }
            }

            header.append("\n---------------------------------------------------------------------------------------------------------\n");

            List<String> allRows = new ArrayList<>();
            while (rs.next()) {
                StringBuilder row = new StringBuilder();
                for (int index : includedColumns) {
                    row.append(rs.getString(index)).append("\t");
                }
                allRows.add(row.toString().trim());
            }

            Collection<String> finalCollection;
            switch (collectionType) {
                case "LinkedList":
                    finalCollection = new LinkedList<>(allRows);
                    break;
                case "HashSet":
                    finalCollection = new HashSet<>(allRows);
                    break;
                case "TreeSet (Ascending)":
                    finalCollection = new TreeSet<>(allRows);
                    break;
                case "TreeSet (Descending)":
                    finalCollection = new TreeSet<>((a, b) -> b.compareTo(a));
                    finalCollection.addAll(allRows);
                    break;
                case "ArrayList":
                default:
                    finalCollection = new ArrayList<>(allRows);
                    break;
            }

            // Build output without printing selected table or collection name
            StringBuilder output = new StringBuilder();
            output.append(header);
            for (String record : finalCollection) {
                output.append(record).append("\n");
            }

            resultArea.setText(output.toString());

        } catch (SQLException e) {
            e.printStackTrace();
            resultArea.setText("Error displaying data: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SwingDatabaseConnectivity app = new SwingDatabaseConnectivity();
            app.setVisible(true);
        });
    }
}
