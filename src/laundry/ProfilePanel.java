package laundry;

import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class ProfilePanel extends JPanel {
    private JTextField txtName, txtUsername;
    private JPasswordField txtPassword, txtConfirmPassword;
    private JButton btnUpdate, btnTogglePassword;
    private String userEmail;
    private JPanel passwordPanel;

    public ProfilePanel(String email) {
        this.userEmail = email;
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));
        initializeUI();
        loadUserProfile();
    }

    private void initializeUI() {
        
        JLabel lblHeader = new JLabel(" My Profile");
        lblHeader.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblHeader.setBorder(BorderFactory.createEmptyBorder(20, 30, 10, 10));
        add(lblHeader, BorderLayout.NORTH);

        
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 30, 10));
        wrapper.setBackground(new Color(245, 245, 245));
        add(wrapper, BorderLayout.CENTER);

        
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                BorderFactory.createEmptyBorder(20, 25, 20, 25)
        ));
        card.setPreferredSize(new Dimension(400, 400));

       
        card.add(createFieldRow("Email Address:", new JLabel(userEmail)));

        
        txtUsername = new JTextField(15);
        card.add(createFieldRow("Username:", txtUsername));

       
        txtName = new JTextField(15);
        card.add(createFieldRow("Name:", txtName));

        
        passwordPanel = new JPanel();
        passwordPanel.setLayout(new BoxLayout(passwordPanel, BoxLayout.Y_AXIS));
        passwordPanel.setBackground(Color.WHITE);
        passwordPanel.setVisible(false);
        txtPassword = new JPasswordField(15);
        txtConfirmPassword = new JPasswordField(15);
        passwordPanel.add(createFieldRow("New Password:", txtPassword));
        passwordPanel.add(createFieldRow("Confirm Password:", txtConfirmPassword));
        card.add(passwordPanel);

        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 10));
        buttonPanel.setBackground(Color.WHITE);
        btnTogglePassword = createStyledButton("Change Password", new Color(70, 130, 180));
        btnTogglePassword.addActionListener(e -> togglePasswordPanel());

        btnUpdate = createStyledButton("💾 Save Changes", new Color(46, 139, 87));
        btnUpdate.addActionListener(e -> updateProfile());

        buttonPanel.add(btnTogglePassword);
        buttonPanel.add(btnUpdate);
        card.add(buttonPanel);

        wrapper.add(card);
    }

    private JPanel createFieldRow(String label, JComponent field) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        row.setBackground(Color.WHITE);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lbl.setPreferredSize(new Dimension(130, 25));

        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(200, 20));

        row.add(lbl);
        row.add(field);
        return row;
    }

    private JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(color.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(color);
            }
        });
        return button;
    }

    private void togglePasswordPanel() {
        passwordPanel.setVisible(!passwordPanel.isVisible());
        btnTogglePassword.setText(passwordPanel.isVisible() ? "Cancel Password Change" : "Change Password");
        revalidate();
        repaint();
    }

    private void loadUserProfile() {
        try (Connection conn = DBUtil.getConnection()) {
            String sql = "SELECT username, name FROM users WHERE email = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, userEmail);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                txtUsername.setText(rs.getString("username"));
                txtName.setText(rs.getString("name"));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading profile.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateProfile() {
        String username = txtUsername.getText().trim();
        String name = txtName.getText().trim();
        String password = new String(txtPassword.getPassword()).trim();
        String confirmPassword = new String(txtConfirmPassword.getPassword()).trim();

        if (username.isEmpty() || name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill out username and name.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!password.isEmpty() && !password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match!", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);

            if (!isUsernameAvailable(conn, username)) {
                JOptionPane.showMessageDialog(this, "Username already taken.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            boolean updated = password.isEmpty()
                ? updateProfileOnly(conn, username, name)
                : updateProfileWithPassword(conn, username, name, password);

            if (updated) {
                conn.commit();
                JOptionPane.showMessageDialog(this, "Profile updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                clearPasswordFields();
            } else {
                conn.rollback();
                JOptionPane.showMessageDialog(this, "Failed to update profile.", "Error", JOptionPane.ERROR_MESSAGE);
            }

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Database error while updating.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean isUsernameAvailable(Connection conn, String username) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(
                "SELECT id FROM users WHERE username = ? AND email <> ?");
        ps.setString(1, username);
        ps.setString(2, userEmail);
        return !ps.executeQuery().next();
    }

    private boolean updateProfileOnly(Connection conn, String username, String name) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(
                "UPDATE users SET username = ?, name = ? WHERE email = ?");
        ps.setString(1, username);
        ps.setString(2, name);
        ps.setString(3, userEmail);
        return ps.executeUpdate() > 0;
    }

    private boolean updateProfileWithPassword(Connection conn, String username, String name, String password) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(
                "UPDATE users SET username = ?, name = ?, password = ? WHERE email = ?");
        ps.setString(1, username);
        ps.setString(2, name);
        ps.setString(3, password); 
        ps.setString(4, userEmail);
        return ps.executeUpdate() > 0;
    }

    private void clearPasswordFields() {
        txtPassword.setText("");
        txtConfirmPassword.setText("");
        passwordPanel.setVisible(false);
        btnTogglePassword.setText("Change Password");
    }
} 