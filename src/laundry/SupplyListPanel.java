package laundry;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class SupplyListPanel extends JPanel {
    private JTextArea supplyField;
    private DefaultTableModel model;
    private JTable table;

    public SupplyListPanel() {
        setLayout(new BorderLayout(20, 0));
        setBackground(new Color(240, 240, 240));

        // --- LEFT: Laundry Supply Form ---
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        formPanel.setPreferredSize(new Dimension(350, 0));

        JLabel formTitle = new JLabel("Laundry Supply Form");
        formTitle.setFont(new Font("Arial", Font.BOLD, 16));
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(formTitle);
        formPanel.add(Box.createVerticalStrut(15));

        JLabel supplyLabel = new JLabel("Supply");
        supplyLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        supplyLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(supplyLabel);

        supplyField = new JTextArea(3, 20);
        supplyField.setLineWrap(true);
        supplyField.setWrapStyleWord(true);
        JScrollPane supplyScroll = new JScrollPane(supplyField);
        supplyScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        formPanel.add(supplyScroll);
        formPanel.add(Box.createVerticalStrut(20));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnPanel.setOpaque(false);

        JButton saveBtn = new JButton("Save");
        saveBtn.setBackground(new Color(33, 150, 243));
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFocusPainted(false);

        JButton cancelBtn = new JButton("Cancel");
        btnPanel.add(saveBtn);
        btnPanel.add(Box.createHorizontalStrut(10));
        btnPanel.add(cancelBtn);

        formPanel.add(btnPanel);

        // --- RIGHT: Table of Supplies ---
        String[] columns = {"#", "Name", "ID", "Action"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                // Only Action column editable (index 3)
                return col == 3;
            }
        };
        table = new JTable(model);
        table.setRowHeight(38);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));

        // Hide the ID column (index 2)
        TableColumn idColumn = table.getColumnModel().getColumn(2);
        idColumn.setMinWidth(0);
        idColumn.setMaxWidth(0);
        idColumn.setPreferredWidth(0);

        table.getColumn("Action").setCellRenderer(new ActionRenderer());
        table.getColumn("Action").setCellEditor(new ActionEditor(new JCheckBox()));

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 20));
        tablePanel.add(tableScroll, BorderLayout.CENTER);

        // --- Layout: Split left and right ---
        add(formPanel, BorderLayout.WEST);
        add(tablePanel, BorderLayout.CENTER);

        // Load supplies from database
        loadSuppliesFromDB();

        // --- Save Button Action: Add new supply to DB ---
        saveBtn.addActionListener(e -> {
            String supply = supplyField.getText().trim();
            if (supply.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter supply name.");
                return;
            }
            if (addSupplyToDB(supply)) {
                loadSuppliesFromDB();  // refresh table after insert
                supplyField.setText("");
            }
        });

        // Cancel Button Action: Clear field
        cancelBtn.addActionListener(e -> supplyField.setText(""));
    }

    private void loadSuppliesFromDB() {
        model.setRowCount(0); // clear table
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, name FROM supply ORDER BY id")) {
            int rowNum = 1;
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                model.addRow(new Object[]{rowNum++, "<html><b>" + name + "</b></html>", id, ""});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading supplies: " + ex.getMessage());
        }
    }

    private boolean addSupplyToDB(String supplyName) {
        // Insert supply with stock = 0 to avoid 'stock' default value error
        String sql = "INSERT INTO supply(name, stock) VALUES(?, 0)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, supplyName);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error adding supply: " + ex.getMessage());
            return false;
        }
    }

    private boolean deleteSupplyFromDB(int id) {
        String sql = "DELETE FROM supply WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error deleting supply: " + ex.getMessage());
            return false;
        }
    }

    // Renderer for Edit/Delete buttons
    static class ActionRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                      boolean hasFocus, int row, int column) {
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            JButton editBtn = new JButton("Edit");
            JButton delBtn = new JButton("Delete");
            editBtn.setBackground(new Color(33, 150, 243));
            editBtn.setForeground(Color.WHITE);
            editBtn.setFocusPainted(false);
            delBtn.setBackground(new Color(220, 53, 69));
            delBtn.setForeground(Color.WHITE);
            delBtn.setFocusPainted(false);
            editBtn.setFont(new Font("Arial", Font.BOLD, 12));
            delBtn.setFont(new Font("Arial", Font.BOLD, 12));
            panel.setOpaque(true);
            panel.setBackground(Color.WHITE);
            panel.add(editBtn);
            panel.add(delBtn);
            return panel;
        }
    }

    // Editor for Edit/Delete buttons
    class ActionEditor extends DefaultCellEditor {
        protected JPanel panel;
        protected JButton editBtn, delBtn;

        public ActionEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            editBtn = new JButton("Edit");
            delBtn = new JButton("Delete");
            editBtn.setBackground(new Color(33, 150, 243));
            editBtn.setForeground(Color.WHITE);
            delBtn.setBackground(new Color(220, 53, 69));
            delBtn.setForeground(Color.WHITE);
            editBtn.setFocusPainted(false);
            delBtn.setFocusPainted(false);
            editBtn.setFont(new Font("Arial", Font.BOLD, 12));
            delBtn.setFont(new Font("Arial", Font.BOLD, 12));
            panel.add(editBtn);
            panel.add(delBtn);

            editBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row != -1) {
                    String html = model.getValueAt(row, 1).toString();
                    String supply = html.replaceAll(".*<b>(.*?)</b>.*", "$1");
                    supplyField.setText(supply);
                    model.removeRow(row);
                }
                fireEditingStopped();
            });

            delBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row != -1) {
                    int confirm = JOptionPane.showConfirmDialog(panel, "Delete this supply?", "Confirm", JOptionPane.YES_NO_OPTION);
                    if (confirm == JOptionPane.YES_OPTION) {
                        int supplyId = (int) model.getValueAt(row, 2); // hidden supply id
                        if (deleteSupplyFromDB(supplyId)) {
                            model.removeRow(row);
                            // Re-number rows
                            for (int i = 0; i < model.getRowCount(); i++) {
                                model.setValueAt(i + 1, i, 0);
                            }
                        }
                    }
                }
                fireEditingStopped();
            });
        }

        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            return panel;
        }
    }
}
