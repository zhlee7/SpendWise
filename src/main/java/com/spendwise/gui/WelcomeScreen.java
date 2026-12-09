package com.spendwise.gui;

import java.awt.*;
import javax.swing.*;

/** Startup welcome artwork and entry button. */
public final class WelcomeScreen {
    private WelcomeScreen() { }
    public static void showWelcome() {
        JDialog dialog = new JDialog((Frame)null, "Welcome to SpendWise", true);
        ImageIcon art = new ImageIcon(WelcomeScreen.class.getResource("/images/wonderland/welcome.png"));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int w = Math.min(1200, Math.min(screen.width-80, (screen.height-100)*16/9));
        int h = w*9/16;
        JPanel panel = new JPanel(null) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                graphics.drawImage(art.getImage(),0,0,getWidth(),getHeight(),this);
            }
        };
        panel.setPreferredSize(new Dimension(w,h));
        JButton enter = new JButton("Enter");
        enter.setBounds((int)(w*86.0/1280),(int)(h*540.0/720),
                (int)(w*332.0/1280),(int)(h*69.0/720));
        enter.setFocusPainted(false); enter.setOpaque(false); enter.setContentAreaFilled(false); enter.setBorderPainted(false);
        enter.setForeground(new Color(0,0,0,0));
        enter.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        enter.addActionListener(e -> { dialog.dispose(); });
        panel.add(enter);
        dialog.setContentPane(panel); dialog.setUndecorated(true); dialog.pack();
        dialog.setLocationRelativeTo(null); dialog.getRootPane().setDefaultButton(enter);
        dialog.setVisible(true);
    }
}
