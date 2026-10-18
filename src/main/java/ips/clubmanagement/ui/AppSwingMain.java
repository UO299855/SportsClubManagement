package ips.clubmanagement.ui;

import ips.clubmanagement.db.AppDatabase;
import com.formdev.flatlaf.IntelliJTheme;
import ips.clubmanagement.ui.util.DialogUtil;

import javax.swing.*;
import java.awt.*;

public class AppSwingMain {

    private final JFrame frame;

    public static void main(String[] args) {
        IntelliJTheme.setup(AppSwingMain.class.getResourceAsStream(
                "/themes/vscode_light.theme.json"));
        EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    AppSwingMain window = new AppSwingMain();
                    window.frame.setVisible(true);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public AppSwingMain() {
        this.frame = new JFrame();
        this.frame.setMinimumSize(new Dimension(500,200));
        this.frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setTitle("App management window");

        JPanel panel = new JPanel(new GridLayout(3, 1));
        frame.add(panel);
        addButtons(panel);
    }

    private void addButtons(JPanel panel) {
        panel.add(getResetDbButton());
        panel.add(getPopulateDb());
        panel.add(getLaunchApp());
    }

    private JButton getResetDbButton() {
        JButton button = new JButton("Resetear la BBDD");
        button.addActionListener((event) -> {
            AppDatabase db=new AppDatabase();
            db.createDatabase(false);
        });
        return button;
    }

    private JButton getPopulateDb() {
        JButton button = new JButton("Rellenar la BBDD");
        button.addActionListener((event) -> {
            AppDatabase db=new AppDatabase();
            db.createDatabase(false);
            db.populateDatabase();
        });
        return button;
    }

    private JButton getLaunchApp() {
        JButton button = new JButton("Lanzar la aplicación");
        button.addActionListener((event) -> {
            ClubManagementWindow window = new ClubManagementWindow();
            //DialogUtil.setDefaultParent(window);
            window.setVisible(true);
        });
        return button;
    }
}