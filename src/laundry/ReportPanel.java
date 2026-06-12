package laundry;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.*;
import java.time.*;
import java.util.Date;

public class ReportPanel extends JPanel {
    private JTable table;
    private DefaultTableModel model;
    private JSpinner dateFromSpinner, dateToSpinner;
    private JButton filterBtn;
    private JTextField searchField;
    private JButton searchBtn;
    private static final int ID_COL_INDEX = 0;
    private Timer searchTimer;

    public ReportPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(new Color(240, 240, 240));

        // Filter Panel
        JPanel filterPanel = new JPanel();
        filterPanel.setBackground(Color.WHITE);
        filterPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 20, 30));
        filterPanel.setLayout(new BorderLayout());

        // Date filter components
        JPanel dateFilterPanel = new JPanel();
        dateFilterPanel.setBackground(Color.WHITE);
        dateFilterPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 30, 10));

        JLabel fromLabel = new JLabel("Date From");
        JLabel toLabel = new JLabel("Date To");

        dateFromSpinner = new JSpinner(new SpinnerDateModel());
        dateFromSpinner.setEditor(new JSpinner.DateEditor(dateFromSpinner, "MM/dd/yyyy"));
        dateFromSpinner.setValue(new Date());

        dateToSpinner = new JSpinner(new SpinnerDateModel());
        dateToSpinner.setEditor(new JSpinner.DateEditor(dateToSpinner, "MM/dd/yyyy"));
        dateToSpinner.setValue(new Date());

        filterBtn = new JButton("Filter");
        filterBtn.setBackground(new Color(33, 150, 243));
        filterBtn.setForeground(Color.WHITE);
        filterBtn.setFocusPainted(false);

        dateFilterPanel.add(fromLabel);
        dateFilterPanel.add(dateFromSpinner);
        dateFilterPanel.add(toLabel);
        dateFilterPanel.add(dateToSpinner);
        dateFilterPanel.add(filterBtn);

        // Search Panel - now placed on the right side
        JPanel searchPanel = new JPanel();
        searchPanel.setBackground(Color.WHITE);
        searchPanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 0));

        JLabel searchLabel = new JLabel("Search:");
        searchField = new JTextField(25);
        searchBtn = new JButton("Search");
        searchBtn.setBackground(new Color(33, 150, 243));
        searchBtn.setForeground(Color.WHITE);
        searchBtn.setFocusPainted(false);

        searchPanel.add(searchLabel);
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);

        // Add both panels to the main filter panel
        filterPanel.add(dateFilterPanel, BorderLayout.WEST);
        filterPanel.add(searchPanel, BorderLayout.EAST);

        add(filterPanel, BorderLayout.NORTH);

        // Table Panel
        String[] columns = {"ID", "Date", "Queue", "Customer Name", "Status", "Total Amount", "Print"};
        model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int col) { return col == 6; }
        };
        table = new JTable(model);
        table.setRowHeight(32);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));

        TableColumn idCol = table.getColumnModel().getColumn(ID_COL_INDEX);
        idCol.setMinWidth(0);
        idCol.setMaxWidth(0);
        idCol.setPreferredWidth(0);

        table.getColumn("Print").setCellRenderer(new ButtonRenderer());
        table.getColumn("Print").setCellEditor(new ButtonEditor(new JCheckBox()));

        // Set custom renderer for the Total Amount column
        table.getColumn("Total Amount").setCellRenderer(new CurrencyRenderer());

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 30));
        add(tableScroll, BorderLayout.CENTER);

        filterBtn.addActionListener(e -> loadReport());
        searchBtn.addActionListener(e -> searchTransactions());
        
        // Setup automatic search with timer
        searchTimer = new Timer(500, e -> searchTransactions());
        searchTimer.setRepeats(false);
        
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                searchTimer.restart();
            }
        });
        
        loadReport();
    }

    private void loadReport() {
        model.setRowCount(0);

        String sql = "SELECT ll.id, ll.date, ll.queue, ll.customer_name, ll.status, ll.total_amount " +
                     "FROM laundry_list ll " +
                     "JOIN laundry_items li ON ll.id = li.laundry_id " + 
                     "WHERE ll.date BETWEEN ? AND ? " +
                     "GROUP BY ll.id, ll.date, ll.queue, ll.customer_name, ll.status, ll.total_amount " +
                     "ORDER BY ll.date";

        LocalDate fromDate = Instant.ofEpochMilli(((Date) dateFromSpinner.getValue()).getTime())
                .atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate toDate = Instant.ofEpochMilli(((Date) dateToSpinner.getValue()).getTime())
                .atZone(ZoneId.systemDefault()).toLocalDate();

        if (fromDate.isAfter(toDate)) {
            JOptionPane.showMessageDialog(this, "The 'From' date must be before the 'To' date.");
            return;
        }

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setDate(1, java.sql.Date.valueOf(fromDate));
            pstmt.setDate(2, java.sql.Date.valueOf(toDate));

            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("id");
                Date d = rs.getDate("date");
                String dateStr = new SimpleDateFormat("MMM dd, yyyy").format(d);
                String queue = rs.getString("queue");
                String customer = rs.getString("customer_name");
                String status = rs.getString("status");
                double totalAmount = rs.getDouble("total_amount");
                model.addRow(new Object[]{id, dateStr, queue, customer, status, totalAmount, "Print"});
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading report: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void searchTransactions() {
        String searchText = searchField.getText().trim();
        
        if (searchText.isEmpty()) {
            loadReport();
            return;
        }

        model.setRowCount(0);

        String sql = "SELECT ll.id, ll.date, ll.queue, ll.customer_name, ll.status, ll.total_amount " +
                     "FROM laundry_list ll " +
                     "JOIN laundry_items li ON ll.id = li.laundry_id " + 
                     "WHERE (ll.queue LIKE ? OR ll.customer_name LIKE ?) " +
                     "AND ll.date BETWEEN ? AND ? " +
                     "GROUP BY ll.id, ll.date, ll.queue, ll.customer_name, ll.status, ll.total_amount " +
                     "ORDER BY ll.date";

        LocalDate fromDate = Instant.ofEpochMilli(((Date) dateFromSpinner.getValue()).getTime())
                .atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate toDate = Instant.ofEpochMilli(((Date) dateToSpinner.getValue()).getTime())
                .atZone(ZoneId.systemDefault()).toLocalDate();

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String searchParam = "%" + searchText + "%";
            pstmt.setString(1, searchParam);
            pstmt.setString(2, searchParam);
            pstmt.setDate(3, java.sql.Date.valueOf(fromDate));
            pstmt.setDate(4, java.sql.Date.valueOf(toDate));

            ResultSet rs = pstmt.executeQuery();
            boolean hasResults = false;
            
            while (rs.next()) {
                hasResults = true;
                int id = rs.getInt("id");
                Date d = rs.getDate("date");
                String dateStr = new SimpleDateFormat("MMM dd, yyyy").format(d);
                String queue = rs.getString("queue");
                String customer = rs.getString("customer_name");
                String status = rs.getString("status");
                double totalAmount = rs.getDouble("total_amount");
                model.addRow(new Object[]{id, dateStr, queue, customer, status, totalAmount, "Print"});
            }

            if (!hasResults) {
                JOptionPane.showMessageDialog(this, 
                    "No transactions found matching: " + searchText, 
                    "No Results", 
                    JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error searching transactions: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void printTransaction(int row) {
        int laundryId = (int) model.getValueAt(row, ID_COL_INDEX);

        try (Connection conn = DBUtil.getConnection()) {
            PreparedStatement psLaundry = conn.prepareStatement(
                "SELECT ll.*, GROUP_CONCAT(li.id) AS item_ids " +
                "FROM laundry_list ll " +
                "LEFT JOIN laundry_items li ON ll.id = li.laundry_id " +
                "WHERE ll.id = ? " +
                "GROUP BY ll.id");
            psLaundry.setInt(1, laundryId);
            ResultSet rsLaundry = psLaundry.executeQuery();

            if (!rsLaundry.next()) {
                JOptionPane.showMessageDialog(this, "Laundry record not found.");
                return;
            }

            String customer = rsLaundry.getString("customer_name");
            String remarks = rsLaundry.getString("remarks");
            double total = rsLaundry.getDouble("total_amount");
            double tendered = rsLaundry.getDouble("amount_tendered");
            double change = rsLaundry.getDouble("change_amount");
            Date date = rsLaundry.getDate("date");
            String queue = rsLaundry.getString("queue");
            String status = rsLaundry.getString("status");

            PreparedStatement psItems = conn.prepareStatement(
                "SELECT lc.category_name, s.name as service_name, li.weight, li.unit_price, li.amount " +
                "FROM laundry_items li " +
                "JOIN laundry_category lc ON li.category_id = lc.id " +
                "LEFT JOIN services s ON li.service_id = s.id " +
                "WHERE li.laundry_id = ?");
            psItems.setInt(1, laundryId);
            ResultSet rsItems = psItems.executeQuery();

            StringBuilder sb = new StringBuilder();
            sb.append("LAUNDRY RECEIPT\n");
            sb.append("----------------------------------------------------------\n");
            sb.append("Queue #: ").append(queue).append("\n");
            sb.append("Date: ").append(new SimpleDateFormat("MMM dd, yyyy").format(date))
              .append(" ").append(new SimpleDateFormat("hh:mm a").format(new Date())).append("\n");
            sb.append("Status: ").append(status).append("\n");
            sb.append("Customer: ").append(customer).append("\n");
            sb.append("Remarks: ").append(remarks == null ? "None" : remarks).append("\n\n");
            
            sb.append("ITEMS:\n");
            sb.append(String.format("%-20s %-15s %8s %12s %12s\n", 
                  "Category", "Service", "Weight", "Unit Price", "Amount"));
            sb.append("----------------------------------------------------------\n");

            boolean hasItems = false;
            while (rsItems.next()) {
                hasItems = true;
                String category = rsItems.getString("category_name");
                String service = rsItems.getString("service_name");
                double weight = rsItems.getDouble("weight");
                double unitPrice = rsItems.getDouble("unit_price");
                double amount = rsItems.getDouble("amount");
                
                sb.append(String.format("%-20s %-15s %8.2f %12.2f %12.2f\n", 
                      category, 
                      service != null ? service : "-", 
                      weight, 
                      unitPrice, 
                      amount));
            }
            
            if (!hasItems) {
                sb.append("No items found for this transaction\n");
            }
            
            sb.append("\n");
            sb.append(String.format("%-42s %12.2f\n", "TOTAL:", total));
            if (status.equals("Paid")) {
                sb.append(String.format("%-42s %12.2f\n", "AMOUNT TENDERED:", tendered));
                sb.append(String.format("%-42s %12.2f\n", "CHANGE:", change));
            }
            sb.append("\nThank you !!!");

            JTextArea previewArea = new JTextArea(sb.toString());
            previewArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            previewArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(previewArea);
            scrollPane.setPreferredSize(new Dimension(600, 400));
            
            int option = JOptionPane.showConfirmDialog(
                this, 
                scrollPane, 
                "Print Preview - " + queue, 
                JOptionPane.OK_CANCEL_OPTION, 
                JOptionPane.PLAIN_MESSAGE);

            if (option == JOptionPane.OK_OPTION) {
                try {
                    previewArea.print();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Printing error: " + ex.getMessage());
                }
            }

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error generating receipt: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    static class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setText("Print");
            setBackground(new Color(33, 150, 243));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setFont(new Font("Arial", Font.BOLD, 12));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            return this;
        }
    }

    static class CurrencyRenderer extends DefaultTableCellRenderer {
        private DecimalFormat format = new DecimalFormat("₱#,##0.00");

        public CurrencyRenderer() {
            setHorizontalAlignment(JLabel.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                     boolean isSelected, boolean hasFocus, int row, int column) {
            if (value instanceof Number) {
                value = format.format(value);
            }
            return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        private JButton button;
        private int selectedRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton("Print");
            button.setBackground(new Color(33, 150, 243));
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setFont(new Font("Arial", Font.BOLD, 12));

            button.addActionListener(e -> {
                fireEditingStopped();
                printTransaction(selectedRow);
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            selectedRow = row;
            return button;
        }
    }
}