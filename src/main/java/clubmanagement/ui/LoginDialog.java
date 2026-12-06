package clubmanagement.ui;

import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.service.auth.AuthenticatedUser;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Modal sign-in dialog shown from the launcher. Employees and members use the
 * same username/password form; the launcher opens the corresponding
 * application based on the authenticated profile.
 */
public class LoginDialog extends JDialog {

    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private AuthenticatedUser authenticatedUser;

    public LoginDialog(JFrame owner) {
        super(owner, "Iniciar sesión", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBorder(new EmptyBorder(24, 28, 20, 28));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Iniciar sesión");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("Accede con tu usuario y contraseña.");
        subtitle.setForeground(new Color(110, 118, 129));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createRigidArea(new Dimension(0, 6)));
        header.add(subtitle);
        content.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(5, 0, 5, 8);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(new JLabel("Usuario:"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        form.add(usernameField, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Contraseña:"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        form.add(passwordField, constraints);

        content.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 10));
        JLabel hint = new JLabel("Los datos de demostración usan la contraseña demo1234.");
        hint.setForeground(new Color(110, 118, 129));
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 11f));
        footer.add(hint, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancelButton = new JButton("Cancelar");
        cancelButton.addActionListener(event -> dispose());
        JButton loginButton = new JButton("Iniciar sesión");
        loginButton.addActionListener(event -> signIn());
        buttons.add(cancelButton);
        buttons.add(loginButton);
        footer.add(buttons, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
        getRootPane().setDefaultButton(loginButton);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                usernameField.requestFocusInWindow();
            }
        });
        pack();
        setLocationRelativeTo(owner);
    }

    public AuthenticatedUser getAuthenticatedUser() {
        return authenticatedUser;
    }

    private void signIn() {
        char[] password = passwordField.getPassword();
        try {
            authenticatedUser = Factories.service.createAuthService()
                    .authenticate(usernameField.getText(), new String(password));
            dispose();
        } catch (BusinessException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "No se ha podido iniciar sesión", JOptionPane.ERROR_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, "No se ha podido iniciar sesión.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }
}
