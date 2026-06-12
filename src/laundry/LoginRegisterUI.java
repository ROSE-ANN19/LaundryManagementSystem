package laundry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class LoginRegisterUI extends JFrame {
    private JPanel mainPanel, formPanel, togglePanel;
    private CardLayout cardLayout;
    private JButton toggleButton;
    private JLabel welcomeLabel;

    public LoginRegisterUI() {
        setTitle("Laundry Management System");
        setSize(700, 400);
        setResizable(false);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // LEFT TOGGLE PANEL WITH BACKGROUND IMAGE
        togglePanel = new JPanel() {
            private Image bgImage = new ImageIcon(getClass().getResource("/laundry/images/BG.jpg")).getImage();
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bgImage != null) {
                    g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
                }
            }
        };
        togglePanel.setOpaque(false);
        togglePanel.setPreferredSize(new Dimension(300, 0));
        togglePanel.setLayout(new GridBagLayout());

        welcomeLabel = new JLabel();
        welcomeLabel.setForeground(Color.BLACK);
        welcomeLabel.setHorizontalAlignment(SwingConstants.CENTER);

        toggleButton = new JButton();
        toggleButton.setFocusPainted(false);
        toggleButton.setBackground(Color.WHITE);
        toggleButton.setForeground(new Color(0, 153, 119));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.gridx = 0;
        gbc.gridy = 0;
        togglePanel.add(welcomeLabel, gbc);
        gbc.gridy++;
        togglePanel.add(toggleButton, gbc);

        // RIGHT FORM PANEL
        cardLayout = new CardLayout();
        formPanel = new JPanel(cardLayout);
        formPanel.add(createRegisterPanel(), "register");
        formPanel.add(createLoginPanel(), "login");
        formPanel.add(createForgotPasswordPanel(), "forgotPassword");
        formPanel.add(createResetPasswordPanel(), "resetPassword");

        cardLayout.show(formPanel, "login");
        updateToggleContent("login");

        // MAIN PANEL
        mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(togglePanel, BorderLayout.WEST);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        add(mainPanel);

        toggleButton.addActionListener(e -> {
            String current = getCurrentForm();
            if (current.equals("login")) {
                cardLayout.show(formPanel, "register");
                updateToggleContent("register");
            } else if (current.equals("register")) {
                cardLayout.show(formPanel, "login");
                updateToggleContent("login");
            }
        });
    }

    private void updateToggleContent(String currentForm) {
        if (currentForm.equals("login")) {
            welcomeLabel.setText("<html><center><h2>Rêve Laundry</h2><br>Welcome to Your Laundry Solution<br>Sign up now!</center></html>");
            toggleButton.setText("SIGN UP");
            toggleButton.setVisible(true);
        } else if (currentForm.equals("register")) {
            welcomeLabel.setText("<html><center><h2>Welcome Back!</h2><br>Already have an account?<br>Sign in now!</center></html>");
            toggleButton.setText("SIGN IN");
            toggleButton.setVisible(true);
        } else {
            toggleButton.setVisible(false);
        }
    }

    private String getCurrentForm() {
        for (Component comp : formPanel.getComponents()) {
            if (comp.isVisible()) {
                if (comp == formPanel.getComponent(0)) return "register";
                if (comp == formPanel.getComponent(1)) return "login";
                if (comp == formPanel.getComponent(2)) return "forgotPassword";
                if (comp == formPanel.getComponent(3)) return "resetPassword";
            }
        }
        return "";
    }

    private boolean isValidEmail(String email) {
        return email.toLowerCase().endsWith("@gmail.com");
    }

    private boolean isValidPassword(String password) {
        return password.length() >= 6;
    }

    private JPanel createRegisterPanel() {
        JPanel register = new JPanel(new GridBagLayout());
        register.setBackground(Color.WHITE);

        JTextField nameField = new JTextField(15);
        JTextField emailField = new JTextField(15);
        JTextField usernameField = new JTextField(15);
        JPasswordField passField = new JPasswordField(15);
        JButton signupBtn = new JButton("SIGN UP");
        signupBtn.setForeground(Color.BLACK);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel nameLabel = new JLabel("Name:");
        nameLabel.setForeground(Color.BLACK);
        register.add(nameLabel, gbc);
        gbc.gridx = 1;
        register.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        JLabel emailLabel = new JLabel("Email:");
        emailLabel.setForeground(Color.BLACK);
        register.add(emailLabel, gbc);
        gbc.gridx = 1;
        register.add(emailField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setForeground(Color.BLACK);
        register.add(usernameLabel, gbc);
        gbc.gridx = 1;
        register.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        JLabel passwordLabel = new JLabel("Password (min 6 characters):");
        passwordLabel.setForeground(Color.BLACK);
        register.add(passwordLabel, gbc);
        gbc.gridx = 1;
        register.add(passField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        gbc.gridwidth = 2;
        register.add(signupBtn, gbc);

        signupBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();
            String username = usernameField.getText().trim();
            String password = String.valueOf(passField.getPassword()).trim();

            if (name.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "⚠️ All fields are required.", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isValidEmail(email)) {
                JOptionPane.showMessageDialog(this, "⚠️ Email must be a valid @gmail.com address", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isValidPassword(password)) {
                JOptionPane.showMessageDialog(this, "⚠️ Password must be at least 6 characters long", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                // Check if email already exists
                PreparedStatement checkEmailStmt = conn.prepareStatement("SELECT * FROM users WHERE email = ?");
                checkEmailStmt.setString(1, email);
                ResultSet emailRs = checkEmailStmt.executeQuery();
                
                if (emailRs.next()) {
                    JOptionPane.showMessageDialog(this, "❌ Email already registered!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // Check if username already exists
                PreparedStatement checkUserStmt = conn.prepareStatement("SELECT * FROM users WHERE username = ?");
                checkUserStmt.setString(1, username);
                ResultSet userRs = checkUserStmt.executeQuery();
                
                if (userRs.next()) {
                    JOptionPane.showMessageDialog(this, "❌ Username already taken!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // Insert new user
                PreparedStatement stmt = conn.prepareStatement("INSERT INTO users (username, password, name, email) VALUES (?, ?, ?, ?)");
                stmt.setString(1, username);
                stmt.setString(2, password);
                stmt.setString(3, name);
                stmt.setString(4, email);

                int rows = stmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "✅ Registered successfully!");
                    cardLayout.show(formPanel, "login");
                    updateToggleContent("login");
                    
                    // Clear fields
                    nameField.setText("");
                    emailField.setText("");
                    usernameField.setText("");
                    passField.setText("");
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "❌ DB Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        return register;
    }

    private JPanel createLoginPanel() {
        JPanel login = new JPanel(new GridBagLayout());
        login.setBackground(Color.WHITE);

        JTextField emailField = new JTextField(15);
        JPasswordField passField = new JPasswordField(15);
        JButton loginBtn = new JButton("LOGIN");
        JButton forgotPassBtn = new JButton("Forgot Password?");
        forgotPassBtn.setForeground(Color.BLUE);
        forgotPassBtn.setBorderPainted(false);
        forgotPassBtn.setContentAreaFilled(false);
        forgotPassBtn.setFocusPainted(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel emailLabel = new JLabel("Email:");
        emailLabel.setForeground(Color.BLACK);
        login.add(emailLabel, gbc);
        gbc.gridx = 1;
        login.add(emailField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setForeground(Color.BLACK);
        login.add(passwordLabel, gbc);
        gbc.gridx = 1;
        login.add(passField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        gbc.gridwidth = 2;
        login.add(loginBtn, gbc);

        gbc.gridy++;
        login.add(forgotPassBtn, gbc);

        loginBtn.addActionListener(e -> {
            String email = emailField.getText().trim();
            String pass = String.valueOf(passField.getPassword()).trim();

            if (email.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "⚠️ Please enter both email and password.", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                PreparedStatement stmt = conn.prepareStatement("SELECT * FROM users WHERE email = ? AND password = ?");
                stmt.setString(1, email);
                stmt.setString(2, pass);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    dispose();
                    new Dashboard(email).setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(this, "❌ Incorrect credentials", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "❌ DB Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        forgotPassBtn.addActionListener(e -> {
            cardLayout.show(formPanel, "forgotPassword");
            updateToggleContent("forgotPassword");
        });

        return login;
    }

    private JPanel createForgotPasswordPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);

        JTextField emailField = new JTextField(15);
        JButton submitBtn = new JButton("Submit");
        JButton backBtn = new JButton("Back to Login");
        backBtn.setForeground(Color.BLUE);
        backBtn.setBorderPainted(false);
        backBtn.setContentAreaFilled(false);
        backBtn.setFocusPainted(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel label = new JLabel("Enter your email:");
        label.setForeground(Color.BLACK);
        panel.add(label, gbc);
        gbc.gridx = 1;
        panel.add(emailField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        gbc.gridwidth = 2;
        panel.add(submitBtn, gbc);

        gbc.gridy++;
        panel.add(backBtn, gbc);

        submitBtn.addActionListener(e -> {
            String email = emailField.getText().trim();
            if (email.isEmpty()) {
                JOptionPane.showMessageDialog(this, "⚠️ Please enter your email", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isValidEmail(email)) {
                JOptionPane.showMessageDialog(this, "⚠️ Email must be a valid @gmail.com address", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                PreparedStatement stmt = conn.prepareStatement("SELECT * FROM users WHERE email = ?");
                stmt.setString(1, email);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    cardLayout.show(formPanel, "resetPassword");
                    updateToggleContent("resetPassword");
                } else {
                    JOptionPane.showMessageDialog(this, "❌ Email not found in our system", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "❌ DB Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        backBtn.addActionListener(e -> {
            cardLayout.show(formPanel, "login");
            updateToggleContent("login");
        });

        return panel;
    }

    private JPanel createResetPasswordPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);

        JPasswordField newPassField = new JPasswordField(15);
        JPasswordField confirmPassField = new JPasswordField(15);
        JButton resetBtn = new JButton("Reset Password");
        JButton backBtn = new JButton("Back");
        backBtn.setForeground(Color.BLUE);
        backBtn.setBorderPainted(false);
        backBtn.setContentAreaFilled(false);
        backBtn.setFocusPainted(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel newPassLabel = new JLabel("New Password (min 6 characters):");
        newPassLabel.setForeground(Color.BLACK);
        panel.add(newPassLabel, gbc);
        gbc.gridx = 1;
        panel.add(newPassField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        JLabel confirmPassLabel = new JLabel("Confirm Password:");
        confirmPassLabel.setForeground(Color.BLACK);
        panel.add(confirmPassLabel, gbc);
        gbc.gridx = 1;
        panel.add(confirmPassField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        gbc.gridwidth = 2;
        panel.add(resetBtn, gbc);

        gbc.gridy++;
        panel.add(backBtn, gbc);

        resetBtn.addActionListener(e -> {
            String newPass = String.valueOf(newPassField.getPassword()).trim();
            String confirmPass = String.valueOf(confirmPassField.getPassword()).trim();

            if (newPass.isEmpty() || confirmPass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "⚠️ Please fill in both fields", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!isValidPassword(newPass)) {
                JOptionPane.showMessageDialog(this, "⚠️ Password must be at least 6 characters long", "Warning", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!newPass.equals(confirmPass)) {
                JOptionPane.showMessageDialog(this, "❌ Passwords don't match", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Get the email from the forgot password panel
            Component[] components = formPanel.getComponents();
            JPanel forgotPanel = (JPanel) components[2];
            JTextField emailField = (JTextField) forgotPanel.getComponent(1);
            String email = emailField.getText().trim();

            try (Connection conn = DBConnection.getConnection()) {
                PreparedStatement stmt = conn.prepareStatement("UPDATE users SET password = ? WHERE email = ?");
                stmt.setString(1, newPass);
                stmt.setString(2, email);
                int rows = stmt.executeUpdate();

                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "✅ Password updated successfully!");
                    cardLayout.show(formPanel, "login");
                    updateToggleContent("login");
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "❌ DB Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        backBtn.addActionListener(e -> {
            cardLayout.show(formPanel, "forgotPassword");
            updateToggleContent("forgotPassword");
        });

        return panel;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginRegisterUI().setVisible(true));
    }
}