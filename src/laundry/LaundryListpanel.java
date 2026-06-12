package laundry;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import javax.swing.RowFilter;

public class LaundryListpanel extends JPanel {
    private DefaultTableModel model;
    private JTable table;
    private JTextField searchField;
    private JButton newLaundryBtn;
    private JButton recycleBinBtn;
    private TableRowSorter<TableModel> sorter;

    public LaundryListpanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(242, 242, 242));

       
        sorter = new TableRowSorter<>();

    
        JPanel topPanel = createTopPanel();
        add(topPanel, BorderLayout.NORTH);

        
        setupTable();
        
       
        refreshData();
        setupEventHandlers();
        
        
        createSidebar();
    }

    private void createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(new Color(230, 230, 230));
        sidebar.setPreferredSize(new Dimension(150, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));

        recycleBinBtn = new JButton("Recycle Bin");
        styleSidebarButton(recycleBinBtn);
        recycleBinBtn.addActionListener(e -> openRecycleBin());
        
        sidebar.add(Box.createVerticalStrut(20));
        sidebar.add(recycleBinBtn);
        sidebar.add(Box.createVerticalGlue());
        
        add(sidebar, BorderLayout.WEST);
    }

    private void styleSidebarButton(JButton button) {
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(130, 35));
        button.setBackground(new Color(70, 130, 180));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
    }

    private void openRecycleBin() {
        RecycleBinDialog binDialog = new RecycleBinDialog(
            (JFrame) SwingUtilities.getWindowAncestor(this)
        );
        binDialog.setVisible(true);
        
        
        refreshData();
    }

    private JPanel createTopPanel() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));

        newLaundryBtn = new JButton("+ New Laundry");
        newLaundryBtn.setBackground(new Color(0, 153, 153));
        newLaundryBtn.setForeground(Color.WHITE);
        newLaundryBtn.setFocusPainted(false);
        newLaundryBtn.setFont(new Font("Arial", Font.BOLD, 14));
        newLaundryBtn.setPreferredSize(new Dimension(160, 35));
        topPanel.add(newLaundryBtn, BorderLayout.WEST);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Search: "));
        searchField = new JTextField(16);
        searchPanel.add(searchField);
        topPanel.add(searchPanel, BorderLayout.EAST);

        return topPanel;
    }

    private void setupTable() {
        String[] columns = {"ID", "Date", "Queue", "Customer Name", "Status", "Action"};
        model = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 5;
            }
        };

        table = new JTable(model);
        table.setRowHeight(32);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.getTableHeader().setBackground(new Color(245, 245, 245));
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.setSelectionBackground(new Color(220, 230, 241));

        
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);

       
        table.getColumn("Status").setCellRenderer(new StatusRenderer());
        table.getColumn("Action").setCellRenderer(new ActionRenderer());
        table.getColumn("Action").setCellEditor(new ActionEditor(new JCheckBox()));

        
        table.setRowSorter(sorter);
        sorter.setModel(model);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        add(scrollPane, BorderLayout.CENTER);
    }

    private void setupEventHandlers() {
        
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                filterTable();
            }
        });

       
        newLaundryBtn.addActionListener(e -> createNewLaundry());
    }

    private void filterTable() {
        String text = searchField.getText();
        if (text.trim().isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text, 2, 3)); 
        }
    }

    private void createNewLaundry() {
        EnhancedNewLaundryDialog dialog = new EnhancedNewLaundryDialog((JFrame) SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
        
        if (dialog.isSaved()) {
            refreshData();
        }
    }

    private void refreshData() {
        try (Connection con = DBUtil.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, date, queue, customer_name, status FROM laundry_list WHERE deleted=0 ORDER BY date DESC")) {
            
            model.setRowCount(0); 
            
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"), 
                    rs.getString("date"), 
                    rs.getString("queue"),
                    rs.getString("customer_name"), 
                    rs.getString("status"),
                    "" 
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading data: " + ex.getMessage());
        }
    }

    static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                    boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setOpaque(true);
            
            String status = value.toString();
            if ("Claimed".equalsIgnoreCase(status)) {
                label.setBackground(new Color(76, 175, 80));
            } else if ("Paid".equalsIgnoreCase(status)) {
                label.setBackground(new Color(255, 193, 7));
            } else {
                label.setBackground(new Color(160, 160, 160));
            }
            label.setForeground(Color.WHITE);
            label.setFont(new Font("Arial", Font.BOLD, 13));
            label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            return label;
        }
    }

    static class ActionRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                      boolean hasFocus, int row, int column) {
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            JButton editBtn = new JButton("Edit");
            JButton delBtn = new JButton("Delete");
            styleButtons(editBtn, delBtn);
            panel.setOpaque(true);
            panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            panel.add(editBtn);
            panel.add(delBtn);
            return panel;
        }

        private static void styleButtons(JButton editBtn, JButton delBtn) {
            editBtn.setBackground(new Color(220, 238, 255));
            editBtn.setForeground(new Color(33, 150, 243));
            editBtn.setFocusPainted(false);
            editBtn.setFont(new Font("Arial", Font.PLAIN, 12));
            delBtn.setBackground(new Color(255, 220, 220));
            delBtn.setForeground(new Color(220, 53, 69));
            delBtn.setFocusPainted(false);
            delBtn.setFont(new Font("Arial", Font.PLAIN, 12));
        }
    }

    class ActionEditor extends DefaultCellEditor {
        private JPanel panel;
        private JButton editBtn;
        private JButton delBtn;
        private int currentRow;

        public ActionEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            editBtn = new JButton("Edit");
            delBtn = new JButton("Delete");
            
            styleButtons(editBtn, delBtn);
            panel.add(editBtn);
            panel.add(delBtn);

            editBtn.addActionListener(e -> {
                fireEditingStopped();
                editLaundry();
            });

            delBtn.addActionListener(e -> {
                fireEditingStopped();
                deleteLaundry();
            });
        }

        private void editLaundry() {
            int viewRow = table.convertRowIndexToModel(currentRow);
            int id = (int) model.getValueAt(viewRow, 0);
            String currentDate = (String) model.getValueAt(viewRow, 1);
            String currentQueue = (String) model.getValueAt(viewRow, 2);
            String currentName = (String) model.getValueAt(viewRow, 3);
            String currentStatus = (String) model.getValueAt(viewRow, 4);
            boolean isClaimed = "Claimed".equalsIgnoreCase(currentStatus);

            EditLaundryDialog editDialog = new EditLaundryDialog(
                    SwingUtilities.getWindowAncestor(LaundryListpanel.this),
                    id,
                    currentDate,
                    currentQueue,
                    currentName,
                    currentStatus,
                    isClaimed
            );
            editDialog.setVisible(true);

            if (editDialog.isSaved()) {
                try (Connection con = DBUtil.getConnection();
                     PreparedStatement ps = con.prepareStatement(
                         "UPDATE laundry_list SET date=?, queue=?, customer_name=?, status=? WHERE id=?")) {
                    
                    ps.setString(1, editDialog.getDate());
                    ps.setString(2, editDialog.getQueue());
                    ps.setString(3, editDialog.getCustomerName());
                    ps.setString(4, editDialog.getStatus());
                    ps.setInt(5, editDialog.getRecordId());
                    
                    int rowsUpdated = ps.executeUpdate();
                    if (rowsUpdated > 0) {
                        refreshData();
                    } else {
                        JOptionPane.showMessageDialog(panel, "No records were updated.");
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(panel, "Error updating data: " + ex.getMessage());
                }
            }
        }

        private void deleteLaundry() {
            int viewRow = table.convertRowIndexToModel(currentRow);
            int id = (int) model.getValueAt(viewRow, 0);
            
            int confirm = JOptionPane.showConfirmDialog(
                panel, 
                "Move this laundry to Recycle Bin?", 
                "Confirm", 
                JOptionPane.YES_NO_OPTION
            );
            
            if (confirm == JOptionPane.YES_OPTION) {
                try (Connection con = DBUtil.getConnection();
                     PreparedStatement ps = con.prepareStatement(
                         "UPDATE laundry_list SET deleted=1, deletion_date=CURRENT_DATE WHERE id=?")) {
                    ps.setInt(1, id);
                    int rowsUpdated = ps.executeUpdate();
                    if (rowsUpdated > 0) {
                        refreshData();
                        JOptionPane.showMessageDialog(panel, "Item moved to Recycle Bin");
                    } else {
                        JOptionPane.showMessageDialog(panel, "No records were moved to Recycle Bin.");
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(panel, "Error moving to Recycle Bin: " + ex.getMessage());
                }
            }
        }

        private void styleButtons(JButton editBtn, JButton delBtn) {
            editBtn.setBackground(new Color(220, 238, 255));
            editBtn.setForeground(new Color(33, 150, 243));
            editBtn.setFocusPainted(false);
            editBtn.setFont(new Font("Arial", Font.PLAIN, 12));
            delBtn.setBackground(new Color(255, 220, 220));
            delBtn.setForeground(new Color(220, 53, 69));
            delBtn.setFocusPainted(false);
            delBtn.setFont(new Font("Arial", Font.PLAIN, 12));
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                   boolean isSelected, int row, int column) {
            currentRow = row;
            return panel;
        }
    }

    static class EditLaundryDialog extends JDialog {
        private JTextField dateField;
        private JTextField queueField;
        private JTextField customerNameField;
        private JComboBox<String> statusBox;
        private boolean saved = false;
        private final int recordId;

        public EditLaundryDialog(Window parent, int id, String date, String queue, 
                               String customerName, String status, boolean isClaimed) {
            super(parent, "Edit Laundry", Dialog.ModalityType.APPLICATION_MODAL);
            this.recordId = id;
            initializeUI(date, queue, customerName, status, isClaimed);
        }

        private void initializeUI(String date, String queue, String customerName, 
                                String status, boolean isClaimed) {
            setSize(350, 300);
            setLocationRelativeTo(getParent());
            setLayout(new BorderLayout(10, 10));
            setResizable(false);

            JPanel formPanel = new JPanel();
            formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
            formPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

            formPanel.add(new JLabel("Date:"));
            dateField = new JTextField(date);
            dateField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            formPanel.add(dateField);
            formPanel.add(Box.createVerticalStrut(10));

            formPanel.add(new JLabel("Queue:"));
            queueField = new JTextField(queue);
            queueField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            formPanel.add(queueField);
            formPanel.add(Box.createVerticalStrut(10));

            formPanel.add(new JLabel("Customer Name:"));
            customerNameField = new JTextField(customerName);
            customerNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            formPanel.add(customerNameField);
            formPanel.add(Box.createVerticalStrut(10));

            formPanel.add(new JLabel("Status:"));
            statusBox = new JComboBox<>(new String[]{"Pending", "Paid", "Claimed"});
            statusBox.setSelectedItem(status);
            formPanel.add(statusBox);

            if (isClaimed) {
                dateField.setEnabled(false);
                queueField.setEnabled(false);
                customerNameField.setEnabled(false);
                statusBox.setEnabled(false);
            }

            add(formPanel, BorderLayout.CENTER);

            JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton saveBtn = new JButton("Save");
            JButton cancelBtn = new JButton("Cancel");
            btnPanel.add(saveBtn);
            btnPanel.add(cancelBtn);
            add(btnPanel, BorderLayout.SOUTH);

            saveBtn.addActionListener(e -> validateAndSave());
            cancelBtn.addActionListener(e -> {
                saved = false;
                dispose();
            });
        }

        private void validateAndSave() {
            if (dateField.getText().trim().isEmpty() ||
                queueField.getText().trim().isEmpty() ||
                customerNameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill in all fields.");
                return;
            }
            
          
            try {
                LocalDate.parse(dateField.getText().trim());
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Invalid date format. Please use YYYY-MM-DD.");
                return;
            }
            
            saved = true;
            dispose();
        }

        public boolean isSaved() {
            return saved;
        }

        public String getDate() {
            return dateField.getText().trim();
        }

        public String getQueue() {
            return queueField.getText().trim();
        }

        public String getCustomerName() {
            return customerNameField.getText().trim();
        }

        public String getStatus() {
            return (String) statusBox.getSelectedItem();
        }

        public int getRecordId() {
            return recordId;
        }
    }

    class RecycleBinDialog extends JDialog {
        private DefaultTableModel binModel;
        private JTable binTable;

        public RecycleBinDialog(Window parent) {
            super(parent, "Recycle Bin", Dialog.ModalityType.APPLICATION_MODAL);
            setSize(800, 500);
            setLocationRelativeTo(parent);
            initializeUI();
            loadRecycleBinData();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            
            
            String[] columns = {"ID", "Date", "Queue", "Customer Name", "Status", "Deletion Date", "Days Left", "Action"};
            binModel = new DefaultTableModel(null, columns) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return col == 7;
                }
            };

            binTable = new JTable(binModel);
            binTable.setRowHeight(35);
            binTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
            binTable.setFont(new Font("Arial", Font.PLAIN, 14));
            
            
            TableColumnModel columnModel = binTable.getColumnModel();
            columnModel.getColumn(0).setMinWidth(0);
            columnModel.getColumn(0).setMaxWidth(0);
            columnModel.getColumn(1).setPreferredWidth(100);
            columnModel.getColumn(2).setPreferredWidth(80);
            columnModel.getColumn(3).setPreferredWidth(150);
            columnModel.getColumn(4).setPreferredWidth(80);
            columnModel.getColumn(5).setPreferredWidth(100);
            columnModel.getColumn(6).setPreferredWidth(80);
            columnModel.getColumn(7).setPreferredWidth(180); 
            
          
            binTable.getColumn("Days Left").setCellRenderer(new DaysLeftRenderer());
            binTable.getColumn("Action").setCellRenderer(new BinActionRenderer());
            binTable.getColumn("Action").setCellEditor(new BinActionEditor(new JCheckBox()));

            JScrollPane scrollPane = new JScrollPane(binTable);
            add(scrollPane, BorderLayout.CENTER);
            
            
            JPanel bottomPanel = new JPanel(new BorderLayout());
            JButton emptyBinBtn = new JButton("Empty Recycle Bin");
            emptyBinBtn.addActionListener(e -> emptyRecycleBin());
            emptyBinBtn.setBackground(new Color(220, 53, 69));
            emptyBinBtn.setForeground(Color.WHITE);
            emptyBinBtn.setFont(new Font("Arial", Font.BOLD, 12));
            
            JButton closeBtn = new JButton("Close");
            closeBtn.addActionListener(e -> dispose());
            closeBtn.setFont(new Font("Arial", Font.BOLD, 12));
            
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            buttonPanel.add(emptyBinBtn);
            buttonPanel.add(closeBtn);
            
            bottomPanel.add(buttonPanel, BorderLayout.EAST);
            add(bottomPanel, BorderLayout.SOUTH);
        }

        private void loadRecycleBinData() {
            try (Connection con = DBUtil.getConnection();
                 Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                     "SELECT id, date, queue, customer_name, status, deletion_date, " +
                     "DATEDIFF(CURRENT_DATE, deletion_date) AS days_passed " +
                     "FROM laundry_list WHERE deleted=1 ORDER BY deletion_date DESC")) {
                
                binModel.setRowCount(0);
                
                while (rs.next()) {
                    int daysPassed = rs.getInt("days_passed");
                    int daysLeft = 30 - daysPassed;
                    
                    binModel.addRow(new Object[]{
                        rs.getInt("id"), 
                        rs.getString("date"), 
                        rs.getString("queue"),
                        rs.getString("customer_name"), 
                        rs.getString("status"),
                        rs.getString("deletion_date"),
                        daysLeft > 0 ? daysLeft : 0,
                        ""
                    });
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error loading Recycle Bin data: " + ex.getMessage());
            }
        }

        private void emptyRecycleBin() {
            int confirm = JOptionPane.showConfirmDialog(
                this,
                "Permanently delete ALL items in Recycle Bin?",
                "Empty Recycle Bin",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );
            
            if (confirm == JOptionPane.YES_OPTION) {
                try (Connection con = DBUtil.getConnection();
                     Statement st = con.createStatement()) {
                    int rowsDeleted = st.executeUpdate("DELETE FROM laundry_list WHERE deleted=1");
                    JOptionPane.showMessageDialog(this, rowsDeleted + " items permanently deleted");
                    loadRecycleBinData();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Error emptying Recycle Bin: " + ex.getMessage());
                }
            }
        }

        class DaysLeftRenderer extends DefaultTableCellRenderer {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                        boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                
                int daysLeft = (int) value;
                if (daysLeft <= 0) {
                    label.setText("Expired");
                    label.setForeground(Color.RED);
                } else if (daysLeft <= 7) {
                    label.setForeground(Color.ORANGE);
                } else {
                    label.setForeground(new Color(0, 100, 0));
                }
                
                return label;
            }
        }

        class BinActionRenderer extends DefaultTableCellRenderer {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                        boolean hasFocus, int row, int column) {
                JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
                panel.setOpaque(true);
                panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
                
                JButton restoreBtn = new JButton("Restore");
                JButton deleteBtn = new JButton("Delete");
                
                
                restoreBtn.setPreferredSize(new Dimension(80, 25));
                deleteBtn.setPreferredSize(new Dimension(80, 25));
                
                restoreBtn.setBackground(new Color(144, 238, 144)); 
                restoreBtn.setForeground(Color.BLACK);
                restoreBtn.setFocusPainted(false);
                restoreBtn.setFont(new Font("Arial", Font.PLAIN, 12));
                
                deleteBtn.setBackground(new Color(255, 182, 193)); 
                deleteBtn.setForeground(Color.BLACK);
                deleteBtn.setFocusPainted(false);
                deleteBtn.setFont(new Font("Arial", Font.PLAIN, 12));
                
                panel.add(restoreBtn);
                panel.add(deleteBtn);
                
                return panel;
            }
        }

        class BinActionEditor extends DefaultCellEditor {
            private JPanel panel;
            private JButton restoreBtn;
            private JButton deleteBtn;
            private int currentRow;

            public BinActionEditor(JCheckBox checkBox) {
                super(checkBox);
                panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
                panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
                
                restoreBtn = new JButton("Restore");
                deleteBtn = new JButton("Delete");
                
                
                restoreBtn.setPreferredSize(new Dimension(80, 25));
                deleteBtn.setPreferredSize(new Dimension(80, 25));
                
                restoreBtn.setBackground(new Color(144, 238, 144));
                restoreBtn.setForeground(Color.BLACK);
                restoreBtn.setFocusPainted(false);
                restoreBtn.setFont(new Font("Arial", Font.PLAIN, 12));
                
                deleteBtn.setBackground(new Color(255, 182, 193));
                deleteBtn.setForeground(Color.BLACK);
                deleteBtn.setFocusPainted(false);
                deleteBtn.setFont(new Font("Arial", Font.PLAIN, 12));
                
                panel.add(restoreBtn);
                panel.add(deleteBtn);

                restoreBtn.addActionListener(e -> {
                    fireEditingStopped();
                    restoreItem();
                });

                deleteBtn.addActionListener(e -> {
                    fireEditingStopped();
                    deleteItemPermanently();
                });
            }

            private void restoreItem() {
                int viewRow = binTable.convertRowIndexToModel(currentRow);
                int id = (int) binModel.getValueAt(viewRow, 0);
                
                try (Connection con = DBUtil.getConnection();
                     PreparedStatement ps = con.prepareStatement(
                         "UPDATE laundry_list SET deleted=0, deletion_date=NULL WHERE id=?")) {
                    ps.setInt(1, id);
                    int rowsUpdated = ps.executeUpdate();
                    if (rowsUpdated > 0) {
                        JOptionPane.showMessageDialog(panel, "Item restored successfully");
                        loadRecycleBinData();
                        LaundryListpanel.this.refreshData();
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(panel, "Error restoring item: " + ex.getMessage());
                }
            }

            private void deleteItemPermanently() {
                int viewRow = binTable.convertRowIndexToModel(currentRow);
                int id = (int) binModel.getValueAt(viewRow, 0);
                
                int confirm = JOptionPane.showConfirmDialog(
                    panel, 
                    "Permanently delete this item?", 
                    "Confirm", 
                    JOptionPane.YES_NO_OPTION
                );
                
                if (confirm == JOptionPane.YES_OPTION) {
                    try (Connection con = DBUtil.getConnection();
                         PreparedStatement ps = con.prepareStatement("DELETE FROM laundry_list WHERE id=?")) {
                        ps.setInt(1, id);
                        int rowsDeleted = ps.executeUpdate();
                        if (rowsDeleted > 0) {
                            JOptionPane.showMessageDialog(panel, "Item permanently deleted");
                            loadRecycleBinData();
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(panel, "Error deleting item: " + ex.getMessage());
                    }
                }
            }

            @Override
            public Component getTableCellEditorComponent(JTable table, Object value,
                                                       boolean isSelected, int row, int column) {
                currentRow = row;
                return panel;
            }
        }
    }
}