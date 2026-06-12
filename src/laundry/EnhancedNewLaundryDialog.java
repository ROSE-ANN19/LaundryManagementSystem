package laundry;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public class EnhancedNewLaundryDialog extends JDialog {
    private JTextField customerNameField;
    private JTextArea remarksArea;
    private JComboBox<String> categoryBox;
    private JComboBox<String> serviceBox;
    private JSpinner weightSpinner;
    private JButton addToListBtn;
    private DefaultTableModel itemsModel;
    private JTable itemsTable;
    private JCheckBox payToggle;
    private JSpinner amountTenderedSpinner;
    private JLabel totalAmountLabel;
    private JLabel totalAmountPay;
    private JLabel changeLabel;
    private JButton saveBtn, cancelBtn;

    private boolean saved = false;
    private Map<String, Double> priceMap = new HashMap<>();
    private Map<String, Double> servicePriceMap = new HashMap<>();
    private int currentLaundryId = -1;
    private TreeMap<Integer, Integer> itemIdMap = new TreeMap<>();
    private boolean isUpdating = false;

    public EnhancedNewLaundryDialog(JFrame parent) {
        super(parent, "New Laundry", true);
        initializeUI();
        setupEventHandlers();
        loadCategoriesFromDB();
        loadPriceMapFromDB();
        loadServicesFromDB();
    }

    private void initializeUI() {
        setSize(800, 650);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(10, 10));

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        
        JPanel customerPanel = new JPanel();
        customerPanel.setLayout(new BoxLayout(customerPanel, BoxLayout.Y_AXIS));
        customerPanel.setBorder(BorderFactory.createTitledBorder("Customer Information"));

        customerPanel.add(new JLabel("Customer Name:"));
        customerNameField = new JTextField();
        customerNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        customerPanel.add(customerNameField);

        customerPanel.add(Box.createVerticalStrut(10));
        customerPanel.add(new JLabel("Remarks:"));
        remarksArea = new JTextArea(3, 20);
        remarksArea.setLineWrap(true);
        remarksArea.setWrapStyleWord(true);
        JScrollPane remarksScroll = new JScrollPane(remarksArea);
        remarksScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        customerPanel.add(remarksScroll);

        mainPanel.add(customerPanel, BorderLayout.NORTH);

        
        JPanel itemsPanel = new JPanel(new BorderLayout());
        itemsPanel.setBorder(BorderFactory.createTitledBorder("Laundry Items"));

        
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        inputPanel.add(new JLabel("Category:"));
        categoryBox = new JComboBox<>();
        categoryBox.setPreferredSize(new Dimension(150, 25));
        inputPanel.add(categoryBox);

        inputPanel.add(new JLabel("Service:"));
        serviceBox = new JComboBox<>();
        serviceBox.setPreferredSize(new Dimension(150, 25));
        inputPanel.add(serviceBox);

        inputPanel.add(new JLabel("Weight (kg):"));
        weightSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        weightSpinner.setPreferredSize(new Dimension(60, 25));
        inputPanel.add(weightSpinner);

        addToListBtn = new JButton("+ Add to List");
        addToListBtn.setBackground(new Color(0, 153, 153));
        addToListBtn.setForeground(Color.WHITE);
        addToListBtn.setFocusPainted(false);
        inputPanel.add(addToListBtn);

        itemsPanel.add(inputPanel, BorderLayout.NORTH);

        
        String[] itemCols = {"Category", "Service", "Weight (kg)", "Unit Price", "Amount", ""};
        itemsModel = new DefaultTableModel(itemCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 2 || col == 5;
            }
        };
        itemsTable = new JTable(itemsModel);
        itemsTable.setRowHeight(30);
        itemsTable.getColumn("").setCellRenderer(new DeleteButtonRenderer());
        itemsTable.getColumn("").setCellEditor(new DeleteButtonEditor(new JCheckBox()));
        itemsTable.getColumn("Weight (kg)").setCellEditor(new SpinnerEditor());

        JScrollPane tableScroll = new JScrollPane(itemsTable);
        itemsPanel.add(tableScroll, BorderLayout.CENTER);

       
        JPanel totalPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        totalPanel.add(new JLabel("Total: "));
        totalAmountLabel = new JLabel("₱0.00");
        totalAmountLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalPanel.add(totalAmountLabel);
        itemsPanel.add(totalPanel, BorderLayout.SOUTH);

        mainPanel.add(itemsPanel, BorderLayout.CENTER);

        
        JPanel paymentPanel = new JPanel();
        paymentPanel.setLayout(new BoxLayout(paymentPanel, BoxLayout.Y_AXIS));
        paymentPanel.setBorder(BorderFactory.createTitledBorder("Payment"));

        payToggle = new JCheckBox("Pay Now");
        payToggle.setFont(new Font("Arial", Font.BOLD, 12));
        paymentPanel.add(payToggle);

        JPanel paymentInputs = new JPanel(new GridLayout(2, 3, 10, 5));
        paymentInputs.add(new JLabel("Amount Tendered:"));
        paymentInputs.add(new JLabel("Total Amount:"));
        paymentInputs.add(new JLabel("Change:"));

        amountTenderedSpinner = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000.0, 50.0));
        amountTenderedSpinner.setEnabled(false);
        paymentInputs.add(amountTenderedSpinner);

        totalAmountPay = new JLabel("₱0.00");
        paymentInputs.add(totalAmountPay);

        changeLabel = new JLabel("₱0.00");
        paymentInputs.add(changeLabel);

        paymentPanel.add(paymentInputs);

        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        saveBtn = new JButton("Save");
        saveBtn.setBackground(new Color(0, 123, 255));
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFocusPainted(false);

        cancelBtn = new JButton("Cancel");
        buttonPanel.add(cancelBtn);
        buttonPanel.add(saveBtn);

        paymentPanel.add(buttonPanel);
        mainPanel.add(paymentPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void setupEventHandlers() {
        addToListBtn.addActionListener(e -> addItemToList());

        itemsModel.addTableModelListener(e -> {
            if (isUpdating) return;
            
            if (e.getType() == TableModelEvent.UPDATE) {
                int row = e.getFirstRow();
                if (row >= 0 && e.getColumn() == 2) { 
                    isUpdating = true;
                    updateItemAmount(row);
                    isUpdating = false;
                }
            }
        });

        payToggle.addActionListener(e -> {
            amountTenderedSpinner.setEnabled(payToggle.isSelected());
            updateTotals();
        });

        amountTenderedSpinner.addChangeListener(e -> updateTotals());

        saveBtn.addActionListener(e -> validateAndSave());

        cancelBtn.addActionListener(e -> {
            saved = false;
            dispose();
        });
    }

    private void addItemToList() {
        String category = (String) categoryBox.getSelectedItem();
        String service = (String) serviceBox.getSelectedItem();
        
        if (category == null || category.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a laundry category.");
            return;
        }

        int weight = (int) weightSpinner.getValue();
        double price = priceMap.getOrDefault(category, 0.0);
        
        // Add service price if selected
        if (service != null && !service.isEmpty()) {
            price += servicePriceMap.getOrDefault(service, 0.0);
        }
        
        double amount = price * weight;

        int row = itemsModel.getRowCount();
        itemsModel.addRow(new Object[]{
            category, 
            service != null && !service.isEmpty() ? service : "-",
            weight, 
            String.format("₱%.2f", price), 
            String.format("₱%.2f", amount), 
            "Delete"
        });

        updateTotals();
    }

    private void updateItemAmount(int row) {
        String category = (String) itemsModel.getValueAt(row, 0);
        String service = (String) itemsModel.getValueAt(row, 1);
        int weight = (int) itemsModel.getValueAt(row, 2);
        
        double price = priceMap.getOrDefault(category, 0.0);
        if (service != null && !service.equals("-")) {
            price += servicePriceMap.getOrDefault(service, 0.0);
        }
        
        double amount = price * weight;
        
        itemsModel.setValueAt(String.format("₱%.2f", price), row, 3);
        itemsModel.setValueAt(String.format("₱%.2f", amount), row, 4);
        updateTotals();
    }

    private void updateTotals() {
        double total = calculateTotal();
        totalAmountLabel.setText(String.format("₱%.2f", total));
        totalAmountPay.setText(String.format("₱%.2f", total));
        
        if (payToggle.isSelected()) {
            double tendered = ((Number) amountTenderedSpinner.getValue()).doubleValue();
            double change = tendered - total;
            changeLabel.setText(String.format("₱%.2f", Math.max(change, 0)));
        } else {
            changeLabel.setText("₱0.00");
        }
    }

    private double calculateTotal() {
        double total = 0.0;
        for (int i = 0; i < itemsModel.getRowCount(); i++) {
            try {
                String amountStr = itemsModel.getValueAt(i, 4).toString().replace("₱", "");
                total += Double.parseDouble(amountStr);
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
        }
        return total;
    }

    private void validateAndSave() {
        if (customerNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter customer name.");
            return;
        }
        
        if (itemsModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Please add at least one laundry item.");
            return;
        }
        
        if (payToggle.isSelected()) {
            double tendered = ((Number) amountTenderedSpinner.getValue()).doubleValue();
            double total = calculateTotal();
            if (tendered < total) {
                JOptionPane.showMessageDialog(this, "Insufficient payment amount.");
                return;
            }
        }
        
        saveAllData();
        saved = true;
        dispose();
    }

    private void saveAllData() {
        createNewLaundryRecord();
        
        if (currentLaundryId <= 0) {
            JOptionPane.showMessageDialog(this, "Failed to create laundry record.");
            return;
        }
        
        for (int i = 0; i < itemsModel.getRowCount(); i++) {
            String category = (String) itemsModel.getValueAt(i, 0);
            String service = (String) itemsModel.getValueAt(i, 1);
            int weight = (int) itemsModel.getValueAt(i, 2);
            double price = priceMap.getOrDefault(category, 0.0);
            
            if (service != null && !service.equals("-")) {
                price += servicePriceMap.getOrDefault(service, 0.0);
            }
            
            double amount = price * weight;
            
            saveItemToDatabase(category, service, weight, price, amount);
        }
        
        updateLaundryRecord();
    }

    private void createNewLaundryRecord() {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement pst = con.prepareStatement(
                 "INSERT INTO laundry_list (customer_name, remarks, date, status, queue) VALUES (?, ?, CURRENT_DATE, 'Pending', ?)",
                 Statement.RETURN_GENERATED_KEYS)) {
            
            String queueNumber = generateQueueNumber(con);
            
            pst.setString(1, customerNameField.getText().trim());
            pst.setString(2, remarksArea.getText().trim());
            pst.setString(3, queueNumber);
            pst.executeUpdate();
            
            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                currentLaundryId = rs.getInt(1);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error creating laundry record: " + ex.getMessage());
        }
    }

    private String generateQueueNumber(Connection con) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT AUTO_INCREMENT FROM information_schema.TABLES " +
                                           "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'laundry_list'")) {
            
            if (rs.next()) {
                int nextId = rs.getInt(1);
                return "L" + (1000 + nextId);
            }
        }
        return "L" + System.currentTimeMillis();
    }

    private int saveItemToDatabase(String category, String service, int weight, double unitPrice, double amount) {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement pst = con.prepareStatement(
                 "INSERT INTO laundry_items (laundry_id, category_id, service_id, weight, unit_price, amount) " +
                 "VALUES (?, (SELECT id FROM laundry_category WHERE category_name = ?), " +
                 "(SELECT id FROM services WHERE name = ?), ?, ?, ?)",
                 Statement.RETURN_GENERATED_KEYS)) {
            
            pst.setInt(1, currentLaundryId);
            pst.setString(2, category);
            pst.setString(3, service.equals("-") ? null : service);
            pst.setInt(4, weight);
            pst.setDouble(5, unitPrice);
            pst.setDouble(6, amount);
            pst.executeUpdate();
            
            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error saving item to database: " + ex.getMessage());
        }
        return -1;
    }

    private void updateLaundryRecord() {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement pst = con.prepareStatement(
                 "UPDATE laundry_list SET remarks = ?, total_amount = ?, amount_tendered = ?, " +
                 "change_amount = ?, status = ? WHERE id = ?")) {
            
            double total = calculateTotal();
            double tendered = payToggle.isSelected() ? ((Number) amountTenderedSpinner.getValue()).doubleValue() : 0;
            double change = payToggle.isSelected() ? (tendered - total) : 0;
            String status = payToggle.isSelected() ? "Paid" : "Pending";
            
            pst.setString(1, remarksArea.getText().trim());
            pst.setDouble(2, total);
            pst.setDouble(3, tendered);
            pst.setDouble(4, change);
            pst.setString(5, status);
            pst.setInt(6, currentLaundryId);
            pst.executeUpdate();
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error updating laundry record: " + ex.getMessage());
        }
    }

    private void loadCategoriesFromDB() {
        try (Connection con = DBUtil.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT category_name FROM laundry_category ORDER BY category_name")) {
            
            categoryBox.removeAllItems();
            while (rs.next()) {
                categoryBox.addItem(rs.getString("category_name"));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading categories: " + ex.getMessage());
        }
    }

    private void loadPriceMapFromDB() {
        priceMap.clear();
        try (Connection con = DBUtil.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT category_name, price_per_kg FROM laundry_category")) {
            
            while (rs.next()) {
                priceMap.put(rs.getString("category_name"), rs.getDouble("price_per_kg"));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading prices: " + ex.getMessage());
        }
    }

    private void loadServicesFromDB() {
        servicePriceMap.clear();
        try (Connection con = DBUtil.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT name, price FROM services ORDER BY name")) {
            
            serviceBox.removeAllItems();
            serviceBox.addItem(""); 
            while (rs.next()) {
                String serviceName = rs.getString("name");
                serviceBox.addItem(serviceName);
                servicePriceMap.put(serviceName, rs.getDouble("price"));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading services: " + ex.getMessage());
        }
    }

    public boolean isSaved() { return saved; }
    public String getCustomerName() { return customerNameField.getText().trim(); }
    public String getRemarks() { return remarksArea.getText().trim(); }
    public double getTotal() { return calculateTotal(); }
    public double getAmountTendered() { return payToggle.isSelected() ? ((Number) amountTenderedSpinner.getValue()).doubleValue() : 0; }
    public double getChangeAmount() { return payToggle.isSelected() ? getAmountTendered() - getTotal() : 0; }

    
    class SpinnerEditor extends AbstractCellEditor implements TableCellEditor {
        final JSpinner spinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));

        public Object getCellEditorValue() {
            return spinner.getValue();
        }

        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            spinner.setValue(Integer.parseInt(value.toString()));
            return spinner;
        }
    }

    class DeleteButtonRenderer extends JButton implements TableCellRenderer {
        public DeleteButtonRenderer() {
            setText("✕");
            setForeground(Color.WHITE);
            setBackground(new Color(220, 53, 69));
            setFocusPainted(false);
            setOpaque(true);
        }

        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            return this;
        }
    }

    class DeleteButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton button;
        private int currentRow;

        public DeleteButtonEditor(JCheckBox checkBox) {
            button = new JButton("✕");
            button.setForeground(Color.WHITE);
            button.setBackground(new Color(220, 53, 69));
            button.setFocusPainted(false);
            button.setOpaque(true);
            
            button.addActionListener(e -> {
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> {
                    int modelRow = itemsTable.convertRowIndexToModel(currentRow);
                    deleteRow(modelRow);
                });
            });
        }

        private void deleteRow(int modelRow) {
            TreeMap<Integer, Integer> newMap = new TreeMap<>();
            for (Map.Entry<Integer, Integer> entry : itemIdMap.entrySet()) {
                if (entry.getKey() < modelRow) {
                    newMap.put(entry.getKey(), entry.getValue());
                } else if (entry.getKey() > modelRow) {
                    newMap.put(entry.getKey() - 1, entry.getValue());
                }
            }
            itemIdMap = newMap;

            itemsModel.removeRow(modelRow);
            updateTotals();
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, 
                                                  boolean isSelected, int row, int column) {
            currentRow = row;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }
}