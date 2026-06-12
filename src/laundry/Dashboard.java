package laundry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;

public class Dashboard extends JFrame {
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private JLabel profitLabel, customerLabel, claimedLabel;

    public Dashboard(String userEmail) {
        setTitle("Rêve Laundry Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(180, 200, 240));
        topBar.setPreferredSize(new Dimension(0, 50));

        
        ImageIcon logoIcon = new ImageIcon(getClass().getResource("/laundry/icons/logo.png"));
        JLabel logo = new JLabel(logoIcon);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 10));

        JLabel title = new JLabel("Rêve Laundry");
        title.setForeground(new Color(33, 37, 41));
        title.setFont(new Font("Arial", Font.BOLD, 18));

        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 10));
        leftTop.setOpaque(false);
        leftTop.add(logo);
        leftTop.add(title);

        
        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        rightTop.setOpaque(false);
        
        JLabel adminLabel = new JLabel("ADMINISTRATOR");
        adminLabel.setFont(new Font("Arial", Font.BOLD, 14));
        adminLabel.setForeground(new Color(33, 37, 41));
        rightTop.add(adminLabel);

        ImageIcon reloadIcon = new ImageIcon(getClass().getResource("/laundry/icons/reload.png"));
        JButton btnReload = new JButton(reloadIcon);
        btnReload.setToolTipText("Reload Current Panel");
        btnReload.setFocusPainted(false);
        btnReload.setBorder(null);
        btnReload.setBackground(new Color(180, 200, 240));
        btnReload.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnReload.setBorder(BorderFactory.createEmptyBorder(5, 20, 5, 20));
        btnReload.addActionListener(e -> reloadCurrentPanel());
        rightTop.add(btnReload);

        topBar.add(leftTop, BorderLayout.WEST);
        topBar.add(rightTop, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        
        JPanel sidebar = new JPanel();
        sidebar.setBackground(new Color(220, 230, 250));
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(createSidebarButton("home.png", "Home"));
        sidebar.add(createSidebarButton("laundry-list.png", "Laundry List"));
        sidebar.add(createSidebarButton("service-list.png", "Service List"));
        sidebar.add(createSidebarButton("laundry-category.png", "Laundry Category"));
        sidebar.add(createSidebarButton("supply-list.png", "Supply List"));
        sidebar.add(createSidebarButton("inventory.png", "Inventory"));
        sidebar.add(createSidebarButton("reports.png", "Reports"));
        sidebar.add(createSidebarButton("profile.png", "Profile"));
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(createSidebarButton("logout.png", "Logout"));

        add(sidebar, BorderLayout.WEST);

       
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        
        addPanelToMain("Home", createDashboardPanel());
        addPanelToMain("Laundry List", new LaundryListpanel());
        addPanelToMain("Service List", new ServiceListPanel());
        addPanelToMain("Laundry Category", new LaundryCategoryPanel());
        addPanelToMain("Supply List", new SupplyListPanel());
        addPanelToMain("Inventory", new InventoryPanel());
        addPanelToMain("Reports", new ReportPanel());
        addPanelToMain("Profile", new ProfilePanel(userEmail));

        add(mainPanel, BorderLayout.CENTER);

       
        for (Component comp : sidebar.getComponents()) {
            if (comp instanceof JButton) {
                JButton btn = (JButton) comp;
                String key = btn.getName();
                btn.addActionListener(e -> {
                    if ("Logout".equals(key)) {
                        int confirm = JOptionPane.showConfirmDialog(this, 
                            "Are you sure you want to logout?", 
                            "Logout Confirmation", 
                            JOptionPane.YES_NO_OPTION);
                        if (confirm == JOptionPane.YES_OPTION) {
                            JOptionPane.showMessageDialog(this, "Logged out successfully.");
                            System.exit(0);
                        }
                    } else {
                        cardLayout.show(mainPanel, key);
                    }
                });
            }
        }
    }

    private void addPanelToMain(String name, JPanel panel) {
        panel.setName(name);
        mainPanel.add(panel, name);
    }

    private JButton createSidebarButton(String iconName, String text) {
        ImageIcon icon = new ImageIcon(getClass().getResource("/laundry/icons/" + iconName));
        JButton btn = new JButton(text, icon);
        btn.setName(text);
        btn.setHorizontalTextPosition(SwingConstants.RIGHT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setIconTextGap(15);
        btn.setMaximumSize(new Dimension(220, 45));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setBackground(new Color(220, 230, 250));
        btn.setForeground(new Color(51, 51, 51));
        btn.setFont(new Font("Arial", Font.PLAIN, 16));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 10));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(new Color(200, 210, 240));
            }

            public void mouseExited(MouseEvent e) {
                btn.setBackground(new Color(220, 230, 250));
            }
        });

        return btn;
    }

    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel();
        panel.setName("Home");
        panel.setBackground(new Color(245, 245, 245));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JPanel cardPanel = new JPanel();
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setMaximumSize(new Dimension(900, 180));
        cardPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        cardPanel.setLayout(new BoxLayout(cardPanel, BoxLayout.Y_AXIS));

        JLabel greeting = new JLabel("Welcome back, Administrator!");
        greeting.setFont(new Font("Arial", Font.PLAIN, 20));
        greeting.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        cardPanel.add(greeting);

        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        statsPanel.setOpaque(false);

        profitLabel = new JLabel("...");
        customerLabel = new JLabel("...");
        claimedLabel = new JLabel("...");

        statsPanel.add(createInfoCard("Total Profit Today", profitLabel, new Color(230, 240, 255)));
        statsPanel.add(createInfoCard("Total Customer Today", customerLabel, new Color(230, 240, 255)));
        statsPanel.add(createInfoCard("Total Claimed Laundry Today", claimedLabel, new Color(230, 240, 255)));

        cardPanel.add(statsPanel);

        panel.add(Box.createVerticalStrut(30));
        panel.add(cardPanel);
        panel.add(Box.createVerticalGlue());

        SwingUtilities.invokeLater(this::loadDashboardStats);

        return panel;
    }

    private JPanel createInfoCard(String title, JLabel valueLabel, Color bgColor) {
        JPanel card = new JPanel();
        card.setBackground(bgColor);
        card.setPreferredSize(new Dimension(250, 80));
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setForeground(new Color(60, 90, 90));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 15, 0, 0));

        valueLabel.setFont(new Font("Arial", Font.BOLD, 22));
        valueLabel.setForeground(new Color(60, 90, 90));
        valueLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 15));
        valueLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.SOUTH);

        return card;
    }

    private void loadDashboardStats() {
        String today = LocalDate.now().toString();
        try (Connection conn = DBUtil.getConnection()) {
            String sql1 = "SELECT IFNULL(SUM(total_amount),0) FROM laundry_list WHERE DATE(date) = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql1)) {
                ps.setString(1, today);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) profitLabel.setText(String.format("%.2f", rs.getDouble(1)));
            }

            String sql2 = "SELECT COUNT(DISTINCT customer_name) FROM laundry_list WHERE DATE(date) = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql2)) {
                ps.setString(1, today);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) customerLabel.setText(String.valueOf(rs.getInt(1)));
            }

            String sql3 = "SELECT COUNT(*) FROM laundry_list WHERE DATE(date) = ? AND status = 'Claimed'";
            try (PreparedStatement ps = conn.prepareStatement(sql3)) {
                ps.setString(1, today);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) claimedLabel.setText(String.valueOf(rs.getInt(1)));
            }
        } catch (Exception e) {
            profitLabel.setText("ERR");
            customerLabel.setText("ERR");
            claimedLabel.setText("ERR");
            e.printStackTrace();
        }
    }

    private void reloadCurrentPanel() {
        Component currentPanel = null;
        String currentPanelName = null;
        
        
        for (Component comp : mainPanel.getComponents()) {
            if (comp.isVisible()) {
                currentPanel = comp;
                currentPanelName = comp.getName();
                break;
            }
        }
        
        if (currentPanel != null) {
            mainPanel.remove(currentPanel);
            
            
            JPanel newPanel = null;
            
            switch (currentPanelName) {
                case "Home":
                    newPanel = createDashboardPanel();
                    break;
                case "Laundry List":
                    newPanel = new LaundryListpanel();
                    break;
                case "Service List":
                    newPanel = new ServiceListPanel();
                    break;
                case "Laundry Category":
                    newPanel = new LaundryCategoryPanel();
                    break;
                case "Supply List":
                    newPanel = new SupplyListPanel();
                    break;
                case "Inventory":
                    newPanel = new InventoryPanel();
                    break;
                case "Reports":
                    newPanel = new ReportPanel();
                    break;
                case "Profile":
                    newPanel = new ProfilePanel("Administrator");
                    break;
            }
            
            if (newPanel != null) {
                newPanel.setName(currentPanelName);
                mainPanel.add(newPanel, currentPanelName);
                cardLayout.show(mainPanel, currentPanelName);
                
                
                if ("Home".equals(currentPanelName)) {
                    loadDashboardStats();
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Dashboard dashboard = new Dashboard("admin@example.com");
            dashboard.setVisible(true);
        });
    }
}