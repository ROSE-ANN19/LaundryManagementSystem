// (unchanged import section)
package laundry;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class ServiceListPanel extends JPanel {
    private DefaultTableModel model;
    private JTable table;
    private JTextField nameField;
    private JTextField priceField;
    private JTextArea descriptionArea;

    public ServiceListPanel() {
        setLayout(new BorderLayout(20, 0));
        setBackground(new Color(240, 240, 240));

        JPanel formPanel = createFormPanel();

        String[] columns = {"ID", "Service Name", "Price", "Description", "Action"};
        model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int col) {
                return col == 4;
            }
        };

        table = new JTable(model);
        configureTable();

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 20));
        tablePanel.add(tableScroll, BorderLayout.CENTER);

        add(formPanel, BorderLayout.WEST);
        add(tablePanel, BorderLayout.CENTER);

        loadServices();
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        formPanel.setPreferredSize(new Dimension(350, 0));

        JLabel formTitle = new JLabel("Service Form");
        formTitle.setFont(new Font("Arial", Font.BOLD, 16));
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(formTitle);
        formPanel.add(Box.createVerticalStrut(15));

        formPanel.add(createLabel("Service Name"));
        nameField = new JTextField();
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        formPanel.add(nameField);
        formPanel.add(Box.createVerticalStrut(10));

        formPanel.add(createLabel("Price"));
        priceField = new JTextField();
        priceField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        formPanel.add(priceField);
        formPanel.add(Box.createVerticalStrut(10));

        formPanel.add(createLabel("Description"));
        descriptionArea = new JTextArea(3, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        formPanel.add(descScroll);
        formPanel.add(Box.createVerticalStrut(20));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnPanel.setOpaque(false);

        JButton saveBtn = createButton("Save", new Color(33, 150, 243));
        saveBtn.addActionListener(this::saveService);

        JButton cancelBtn = createButton("Cancel", new Color(108, 117, 125));
        cancelBtn.addActionListener(e -> clearForm());

        btnPanel.add(saveBtn);
        btnPanel.add(Box.createHorizontalStrut(10));
        btnPanel.add(cancelBtn);

        formPanel.add(btnPanel);
        return formPanel;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.PLAIN, 14));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JButton createButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(100, 30));
        return button;
    }

    private void configureTable() {
        table.setRowHeight(38);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumn("Action").setCellRenderer(new ActionRenderer());
        table.getColumn("Action").setCellEditor(new ActionEditor(new JCheckBox()));
    }

    private void clearForm() {
        nameField.setText("");
        priceField.setText("");
        descriptionArea.setText("");
        table.clearSelection();
    }

    private void saveService(ActionEvent e) {
        String name = nameField.getText().trim();
        String priceStr = priceField.getText().trim();
        String description = descriptionArea.getText().trim();

        if (name.isEmpty() || priceStr.isEmpty()) {
            showError("Please enter service name and price.");
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException ex) {
            showError("Price must be a valid number.");
            return;
        }

        if (table.getSelectedRow() >= 0) {
            updateService(name, price, description);
        } else {
            addService(name, price, description);
        }
    }

    private void addService(String name, double price, String description) {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO services (name, price, description) VALUES (?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setString(3, description);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getInt(1), name,
                            String.format("%.2f", price),
                            description, ""
                    });
                }
            }

            clearForm();
        } catch (Exception ex) {
            showError("Error adding service: " + ex.getMessage());
        }
    }

    private void updateService(String name, double price, String description) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;

        int modelRow = table.convertRowIndexToModel(viewRow);
        int id = (int) model.getValueAt(modelRow, 0);

        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE services SET name = ?, price = ?, description = ? WHERE id = ?")) {

            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setString(3, description);
            ps.setInt(4, id);
            ps.executeUpdate();

            model.setValueAt(name, modelRow, 1);
            model.setValueAt(String.format("%.2f", price), modelRow, 2);
            model.setValueAt(description, modelRow, 3);

            clearForm();
        } catch (Exception ex) {
            showError("Error updating service: " + ex.getMessage());
        }
    }

    private void loadServices() {
        model.setRowCount(0);
        try (Connection con = DBUtil.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name, price, description FROM services ORDER BY name")) {

            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("name"),
                        String.format("%.2f", rs.getDouble("price")),
                        rs.getString("description"),
                        ""
                });
            }
        } catch (Exception ex) {
            showError("Error loading services: " + ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    static class ActionRenderer extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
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
            if (modelRow < 0 || modelRow >= model.getRowCount()) return;
            nameField.setText((String) model.getValueAt(modelRow, 1));
            priceField.setText((String) model.getValueAt(modelRow, 2));
            descriptionArea.setText((String) model.getValueAt(modelRow, 3));
            table.setRowSelectionInterval(editingRow, editingRow);
            fireEditingStopped();
        }

        private void handleDeleteAction() {
            if (editingRow < 0) return;
            int modelRow = table.convertRowIndexToModel(editingRow);
            if (modelRow < 0 || modelRow >= model.getRowCount()) return;

            int id = (int) model.getValueAt(modelRow, 0);
            String name = (String) model.getValueAt(modelRow, 1);

            int confirm = JOptionPane.showConfirmDialog(panel,
                    "Delete service '" + name + "'?", "Confirm Delete", JOptionPane.YES_NO_OPTION);

            fireEditingStopped(); // ✅ FIX: Stop editing BEFORE removing the row

            if (confirm == JOptionPane.YES_OPTION) {
                deleteServiceFromDatabase(id, modelRow);
            }
        }

        private void deleteServiceFromDatabase(int id, int modelRow) {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM services WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                model.removeRow(modelRow);
                clearForm();
                editingRow = -1;
            } catch (Exception ex) {
                showError("Error deleting service: " + ex.getMessage());
            }
        }

        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            editingRow = row;
            panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return panel;
        }
    }
}
