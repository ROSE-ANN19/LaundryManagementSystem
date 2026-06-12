package laundry;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Date;

public class InventoryPanel extends JPanel {
    private DefaultTableModel inventoryModel, inoutModel;
    private JTable inventoryTable, inoutTable;
    private JComboBox<String> showEntriesBox1, showEntriesBox2;
    private JTextField searchField1, searchField2;
    private JButton manageSupplyBtn;

    public InventoryPanel() {
        setLayout(new GridLayout(1, 2, 20, 0));
        setBackground(new Color(240, 240, 240));

        
        JPanel inventoryPanel = new JPanel(new BorderLayout());
        inventoryPanel.setBackground(Color.WHITE);
        inventoryPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 10));

        JLabel inventoryLabel = new JLabel("Inventory");
        inventoryLabel.setFont(new Font("Arial", Font.BOLD, 20));
        inventoryPanel.add(inventoryLabel, BorderLayout.NORTH);

        
        JPanel controlPanel1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        showEntriesBox1 = new JComboBox<>(new String[]{"10", "25", "50", "100"});
        searchField1 = new JTextField(15);
        controlPanel1.add(new JLabel("Show"));
        controlPanel1.add(showEntriesBox1);
        controlPanel1.add(new JLabel("entries   Search:"));
        controlPanel1.add(searchField1);
        inventoryPanel.add(controlPanel1, BorderLayout.SOUTH);

        
        inventoryModel = new DefaultTableModel(new Object[]{"#", "Supply Name", "Stock Available"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        inventoryTable = new JTable(inventoryModel);
        inventoryTable.setRowHeight(30);
        inventoryTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        JScrollPane inventoryScroll = new JScrollPane(inventoryTable);
        inventoryPanel.add(inventoryScroll, BorderLayout.CENTER);

        
        JPanel inoutPanel = new JPanel(new BorderLayout());
        inoutPanel.setBackground(Color.WHITE);
        inoutPanel.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 20));

        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel inoutLabel = new JLabel("Supply In/Out List");
        inoutLabel.setFont(new Font("Arial", Font.BOLD, 20));
        topPanel.add(inoutLabel, BorderLayout.WEST);
        manageSupplyBtn = new JButton("Manage Supply");
        topPanel.add(manageSupplyBtn, BorderLayout.EAST);
        inoutPanel.add(topPanel, BorderLayout.NORTH);

        
        JPanel controlPanel2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        showEntriesBox2 = new JComboBox<>(new String[]{"10", "25", "50", "100"});
        searchField2 = new JTextField(15);
        controlPanel2.add(new JLabel("Show"));
        controlPanel2.add(showEntriesBox2);
        controlPanel2.add(new JLabel("entries   Search:"));
        controlPanel2.add(searchField2);
        inoutPanel.add(controlPanel2, BorderLayout.SOUTH);

        
        inoutModel = new DefaultTableModel(new Object[]{"Date", "Supply Name", "Qty", "Type", "Action", "ID"}, 0) {
            public boolean isCellEditable(int r, int c) { return c == 4; }
        };
        inoutTable = new JTable(inoutModel);
        inoutTable.setRowHeight(30);
        inoutTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));

        
        TableColumn idCol = inoutTable.getColumnModel().getColumn(5);
        idCol.setMinWidth(0);
        idCol.setMaxWidth(0);
        idCol.setPreferredWidth(0);

        inoutTable.getColumn("Action").setCellRenderer(new ActionRenderer());
        inoutTable.getColumn("Action").setCellEditor(new ActionEditor(new JCheckBox()));

        JScrollPane inoutScroll = new JScrollPane(inoutTable);
        inoutPanel.add(inoutScroll, BorderLayout.CENTER);

       
        add(inventoryPanel);
        add(inoutPanel);

        
        loadInventory();
        loadSupplyInOut();

        
        setupSearch(inventoryTable, inventoryModel, searchField1);
        setupSearch(inoutTable, inoutModel, searchField2);

       
        manageSupplyBtn.addActionListener(e -> {
            ManageSupplyDialog dialog = new ManageSupplyDialog();
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
            if (dialog.isSaved()) {
                loadInventory();
                loadSupplyInOut();
            }
        });
    }

    private void loadInventory() {
        inventoryModel.setRowCount(0);
        try (Connection conn = DBUtil.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name, stock FROM supply ORDER BY id")) {
            int i = 1;
            while (rs.next()) {
                inventoryModel.addRow(new Object[]{
                    i++, rs.getString("name"), rs.getInt("stock")
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading inventory: " + e.getMessage());
        }
    }

    private void loadSupplyInOut() {
        inoutModel.setRowCount(0);
        String sql = "SELECT io.id, io.date, s.name, io.qty, io.type " +
                     "FROM supply_inout io " +
                     "JOIN supply s ON io.supply_id = s.id " +
                     "ORDER BY io.date DESC";
        try (Connection conn = DBUtil.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                inoutModel.addRow(new Object[]{
                    rs.getDate("date"),
                    rs.getString("name"),
                    rs.getInt("qty"),
                    rs.getString("type"),
                    "",
                    rs.getInt("id") 
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading supply in/out: " + e.getMessage());
        }
    }

    private void setupSearch(JTable table, DefaultTableModel model, JTextField searchField) {
        TableRowSorter<TableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            private void filter() {
                String text = searchField.getText();
                if (text.trim().length() == 0) {
                    sorter.setRowFilter(null);
                } else {
                    sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text));
                }
            }
        });
    }

    
    static class ActionRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                      boolean hasFocus, int row, int column) {
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            JButton editBtn = new JButton("✎");
            JButton delBtn = new JButton("🗑");
            editBtn.setBackground(new Color(33, 150, 243));
            editBtn.setForeground(Color.WHITE);
            delBtn.setBackground(new Color(220, 53, 69));
            delBtn.setForeground(Color.WHITE);
            editBtn.setFocusPainted(false);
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

   
    class ActionEditor extends DefaultCellEditor {
        protected JPanel panel;
        protected JButton editBtn, delBtn;

        public ActionEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            editBtn = new JButton("✎");
            delBtn = new JButton("🗑");
            panel.add(editBtn);
            panel.add(delBtn);

            editBtn.addActionListener(e -> {
                int row = inoutTable.getSelectedRow();
                if (row != -1) {
                    int modelRow = inoutTable.convertRowIndexToModel(row);
                    int id = (int) inoutModel.getValueAt(modelRow, 5);
                    ManageSupplyDialog dialog = new ManageSupplyDialog(id);
                    dialog.setLocationRelativeTo(InventoryPanel.this);
                    dialog.setVisible(true);
                    if (dialog.isSaved()) {
                        loadInventory();
                        loadSupplyInOut();
                    }
                }
                fireEditingStopped();
            });

            delBtn.addActionListener(e -> {
                int row = inoutTable.getSelectedRow();
                if (row != -1) {
                    int modelRow = inoutTable.convertRowIndexToModel(row);
                    int id = (int) inoutModel.getValueAt(modelRow, 5);
                    int confirm = JOptionPane.showConfirmDialog(panel, "Delete this record?", "Confirm", JOptionPane.YES_NO_OPTION);
                    if (confirm == JOptionPane.YES_OPTION) {
                        deleteSupplyInOut(id);
                        loadInventory();
                        loadSupplyInOut();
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

    private void deleteSupplyInOut(int id) {
        String sql = "DELETE FROM supply_inout WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error deleting supply in/out record: " + e.getMessage());
        }
    }

   
    class ManageSupplyDialog extends JDialog {
        private boolean saved = false;
        private JComboBox<String> supplyCombo;
        private JTextField qtyField;
        private JComboBox<String> typeCombo;
        private JButton saveBtn, cancelBtn;
        private int editId = -1;

        public ManageSupplyDialog() {
            this(-1);
        }

        public ManageSupplyDialog(int id) {
            super((Frame) SwingUtilities.getWindowAncestor(InventoryPanel.this), true);
            setTitle(id == -1 ? "Add Supply Transaction" : "Edit Supply Transaction");
            setSize(350, 250);
            setLayout(new BorderLayout(10, 10));
            setResizable(false);

            JPanel formPanel = new JPanel();
            formPanel.setLayout(new GridLayout(4, 2, 10, 10));
            formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

            formPanel.add(new JLabel("Supply:"));
            supplyCombo = new JComboBox<>();
            loadSuppliesToCombo();
            formPanel.add(supplyCombo);

            formPanel.add(new JLabel("Quantity:"));
            qtyField = new JTextField();
            formPanel.add(qtyField);

            formPanel.add(new JLabel("Type:"));
            typeCombo = new JComboBox<>(new String[]{"IN", "OUT"});
            formPanel.add(typeCombo);

            add(formPanel, BorderLayout.CENTER);

            JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            saveBtn = new JButton("Save");
            cancelBtn = new JButton("Cancel");
            btnPanel.add(saveBtn);
            btnPanel.add(cancelBtn);
            add(btnPanel, BorderLayout.SOUTH);

            if (id != -1) {
                loadData(id);
                editId = id;
            }

            saveBtn.addActionListener(e -> saveData());
            cancelBtn.addActionListener(e -> dispose());
        }

        private void loadSuppliesToCombo() {
            try (Connection conn = DBUtil.getConnection();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id, name FROM supply ORDER BY name")) {
                supplyCombo.removeAllItems();
                while (rs.next()) {
                    supplyCombo.addItem(rs.getInt("id") + " - " + rs.getString("name"));
                }
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Error loading supplies: " + e.getMessage());
            }
        }

        private void loadData(int id) {
            String sql = "SELECT supply_id, qty, type FROM supply_inout WHERE id = ?";
            try (Connection conn = DBUtil.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, id);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    int supplyId = rs.getInt("supply_id");
                    int qty = rs.getInt("qty");
                    String type = rs.getString("type");

                    
                    for (int i = 0; i < supplyCombo.getItemCount(); i++) {
                        String item = supplyCombo.getItemAt(i);
                        if (item.startsWith(supplyId + " -")) {
                            supplyCombo.setSelectedIndex(i);
                            break;
                        }
                    }
                    qtyField.setText(String.valueOf(qty));
                    typeCombo.setSelectedItem(type);
                }
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Error loading record: " + e.getMessage());
            }
        }

        private void saveData() {
            if (qtyField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter quantity.");
                return;
            }
            int qty;
            try {
                qty = Integer.parseInt(qtyField.getText().trim());
                if (qty <= 0) {
                    JOptionPane.showMessageDialog(this, "Quantity must be positive.");
                    return;
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid quantity.");
                return;
            }

            if (supplyCombo.getSelectedItem() == null) {
                JOptionPane.showMessageDialog(this, "Please select a supply.");
                return;
            }

            String supplyItem = (String) supplyCombo.getSelectedItem();
            int supplyId = Integer.parseInt(supplyItem.split(" - ")[0]);
            String type = (String) typeCombo.getSelectedItem();

            try (Connection conn = DBUtil.getConnection()) {
                conn.setAutoCommit(false);
                if (editId == -1) {
                    
                    String insertSql = "INSERT INTO supply_inout(supply_id, date, qty, type) VALUES (?, NOW(), ?, ?)";
                    try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                        pstmt.setInt(1, supplyId);
                        pstmt.setInt(2, qty);
                        pstmt.setString(3, type);
                        pstmt.executeUpdate();
                    }
                } else {
                    
                    String updateSql = "UPDATE supply_inout SET supply_id = ?, qty = ?, type = ? WHERE id = ?";
                    try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                        pstmt.setInt(1, supplyId);
                        pstmt.setInt(2, qty);
                        pstmt.setString(3, type);
                        pstmt.setInt(4, editId);
                        pstmt.executeUpdate();
                    }
                }

                
                String stockSql = "SELECT stock FROM supply WHERE id = ?";
                int currentStock = 0;
                try (PreparedStatement pstmt = conn.prepareStatement(stockSql)) {
                    pstmt.setInt(1, supplyId);
                    ResultSet rs = pstmt.executeQuery();
                    if (rs.next()) {
                        currentStock = rs.getInt("stock");
                    }
                }

                int newStock = currentStock;
                if (editId == -1) {
                    newStock = type.equals("IN") ? currentStock + qty : currentStock - qty;
                } else {
                    
                }

                if (newStock < 0) {
                    JOptionPane.showMessageDialog(this, "Stock cannot be negative.");
                    conn.rollback();
                    return;
                }

                String updateStockSql = "UPDATE supply SET stock = ? WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updateStockSql)) {
                    pstmt.setInt(1, newStock);
                    pstmt.setInt(2, supplyId);
                    pstmt.executeUpdate();
                }

                conn.commit();
                saved = true;
                dispose();
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Error saving data: " + e.getMessage());
            }
        }

        public boolean isSaved() {
            return saved;
        }
    }
}
