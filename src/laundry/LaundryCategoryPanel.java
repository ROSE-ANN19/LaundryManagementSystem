package laundry;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class LaundryCategoryPanel extends JPanel {
    private DefaultTableModel model;
    private JTable table;
    private JTextField categoryField;
    private JTextField priceField;
    private int selectedRow = -1;

    public LaundryCategoryPanel() {
        setLayout(new BorderLayout(20, 0));
        setBackground(new Color(240, 240, 240));

        
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        formPanel.setPreferredSize(new Dimension(350, 0));

        JLabel formTitle = new JLabel("Laundry Category Form");
        formTitle.setFont(new Font("Arial", Font.BOLD, 16));
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(formTitle);
        formPanel.add(Box.createVerticalStrut(15));

        JLabel catLabel = new JLabel("Category");
        catLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        catLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(catLabel);

        categoryField = new JTextField();
        categoryField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        formPanel.add(categoryField);
        formPanel.add(Box.createVerticalStrut(10));

        JLabel priceLabel = new JLabel("Price per kg.");
        priceLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        priceLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(priceLabel);

        priceField = new JTextField();
        priceField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        formPanel.add(priceField);
        formPanel.add(Box.createVerticalStrut(20));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnPanel.setOpaque(false);

        JButton saveBtn = new JButton("Save");
        saveBtn.setBackground(new Color(33, 150, 243));
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFocusPainted(false);
        saveBtn.setPreferredSize(new Dimension(100, 30));

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.setBackground(new Color(108, 117, 125));
        cancelBtn.setForeground(Color.WHITE);
        cancelBtn.setFocusPainted(false);
        cancelBtn.setPreferredSize(new Dimension(100, 30));

        btnPanel.add(saveBtn);
        btnPanel.add(Box.createHorizontalStrut(10));
        btnPanel.add(cancelBtn);

        formPanel.add(btnPanel);

        
        String[] columns = {"ID", "Category Name", "Price per kg", "Action"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 3;
            }
        };
        table = new JTable(model);
        table.setRowHeight(38);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.getColumn("Action").setCellRenderer(new ActionRenderer());
        table.getColumn("Action").setCellEditor(new ActionEditor(new JCheckBox()));

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 20));
        tablePanel.add(tableScroll, BorderLayout.CENTER);

        add(formPanel, BorderLayout.WEST);
        add(tablePanel, BorderLayout.CENTER);

        
        loadCategories();

       
        saveBtn.addActionListener(e -> {
            String cat = categoryField.getText().trim();
            String priceStr = priceField.getText().trim();
            
            if (cat.isEmpty() || priceStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter both category and price.");
                return;
            }
            
            double price;
            try {
                price = Double.parseDouble(priceStr);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Price must be a valid number.");
                return;
            }
            
            if (selectedRow >= 0) {
                updateCategory(cat, price);
            } else {
                addCategory(cat, price);
            }
        });

        
        cancelBtn.addActionListener(e -> {
            clearForm();
        });
    }

    private void loadCategories() {
        model.setRowCount(0);
        try (Connection con = DBUtil.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, category_name, price_per_kg FROM laundry_category ORDER BY category_name")) {
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("category_name"),
                        String.format("%.2f", rs.getDouble("price_per_kg")),
                        ""
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading categories: " + ex.getMessage());
        }
    }

    private void addCategory(String category, double price) {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO laundry_category (category_name, price_per_kg) VALUES (?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            
            ps.setString(1, category);
            ps.setDouble(2, price);
            ps.executeUpdate();
            
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getInt(1),
                            category,
                            String.format("%.2f", price),
                            ""
                    });
                }
            }
            
            clearForm();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error adding category: " + ex.getMessage());
        }
    }

    private void updateCategory(String category, double price) {
        if (selectedRow < 0) return;
        
        int modelRow = table.convertRowIndexToModel(selectedRow);
        int id = (int) model.getValueAt(modelRow, 0);
        
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE laundry_category SET category_name = ?, price_per_kg = ? WHERE id = ?")) {
            
            ps.setString(1, category);
            ps.setDouble(2, price);
            ps.setInt(3, id);
            ps.executeUpdate();
            
            model.setValueAt(category, modelRow, 1);
            model.setValueAt(String.format("%.2f", price), modelRow, 2);
            
            clearForm();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error updating category: " + ex.getMessage());
        }
    }

    private void clearForm() {
        categoryField.setText("");
        priceField.setText("");
        table.clearSelection();
        selectedRow = -1;
    }

    
    static class ActionRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            panel.setOpaque(true);
            panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            
            JButton editBtn = createStyledButton("Edit", new Color(33, 150, 243));
            JButton delBtn = createStyledButton("Delete", new Color(220, 53, 69));
            
            panel.add(editBtn);
            panel.add(delBtn);
            return panel;
        }

        private static JButton createStyledButton(String text, Color bgColor) {
            JButton button = new JButton(text);
            button.setBackground(bgColor);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setFont(new Font("Arial", Font.BOLD, 12));
            button.setPreferredSize(new Dimension(80, 30));
            return button;
        }
    }

    
    class ActionEditor extends DefaultCellEditor {
        private final JPanel panel;
        private final JButton editBtn, delBtn;
        private int editingRow;

        public ActionEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            panel.setOpaque(true);
            
            editBtn = createActionButton("Edit", new Color(33, 150, 243));
            delBtn = createActionButton("Delete", new Color(220, 53, 69));
            
            panel.add(editBtn);
            panel.add(delBtn);

            editBtn.addActionListener(e -> handleEditAction());
            delBtn.addActionListener(e -> handleDeleteAction());
        }

        private JButton createActionButton(String text, Color bgColor) {
            JButton button = new JButton(text);
            button.setBackground(bgColor);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setFont(new Font("Arial", Font.BOLD, 12));
            button.setPreferredSize(new Dimension(80, 30));
            return button;
        }

        private void handleEditAction() {
            if (editingRow < 0) return;
            int modelRow = table.convertRowIndexToModel(editingRow);
            
            categoryField.setText((String) model.getValueAt(modelRow, 1));
            priceField.setText((String) model.getValueAt(modelRow, 2));
            
            selectedRow = editingRow;
            table.setRowSelectionInterval(editingRow, editingRow);
            fireEditingStopped();
        }

        private void handleDeleteAction() {
            if (editingRow < 0) return;
            int modelRow = table.convertRowIndexToModel(editingRow);
            
            int id = (int) model.getValueAt(modelRow, 0);
            String category = (String) model.getValueAt(modelRow, 1);

            int confirm = JOptionPane.showConfirmDialog(panel,
                    "Delete category '" + category + "'?", "Confirm Delete", JOptionPane.YES_NO_OPTION);

            fireEditingStopped();

            if (confirm == JOptionPane.YES_OPTION) {
                deleteCategoryFromDatabase(id, modelRow);
            }
        }

        private void deleteCategoryFromDatabase(int id, int modelRow) {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM laundry_category WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                model.removeRow(modelRow);
                clearForm();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Error deleting category: " + ex.getMessage());
            }
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            editingRow = row;
            panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return panel;
        }
    }
}