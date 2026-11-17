package com.parking.ui.gui.views;

import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class AuthView extends JPanel {
    private final JPanel form;
    private final JButton loginTab;
    private final JButton signupTab;

    public AuthView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new GridLayout(1, 2));
        setBackground(UITheme.CREAM);
        add(new PhotoPanel());

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(UITheme.CREAM);
        form = new JPanel();
        form.setBackground(UITheme.CREAM);
        form.setBorder(new EmptyBorder(35, 40, 35, 40));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        loginTab = UITheme.button("Se connecter", true);
        signupTab = UITheme.button("Créer un compte", false);
        loginTab.addActionListener(e -> showLogin(navigate));
        signupTab.addActionListener(e -> showSignup(navigate));
        buildLogin(navigate);
        right.add(form);
        add(right);
    }

    private void showLogin(java.util.function.Consumer<Router.Screen> navigate) {
        form.removeAll();
        buildLogin(navigate);
        form.revalidate();
        form.repaint();
    }

    private void showSignup(java.util.function.Consumer<Router.Screen> navigate) {
        form.removeAll();
        buildSignup(navigate);
        form.revalidate();
        form.repaint();
    }

    private void buildLogin(java.util.function.Consumer<Router.Screen> navigate) {
        JPanel tabs = tabs();
        form.add(tabs);
        form.add(Box.createVerticalStrut(40));
        JLabel title = UITheme.title("Connexion");
        title.setFont(new Font("Century Gothic", Font.BOLD, 36));
        form.add(title);
        form.add(required());
        form.add(Box.createVerticalStrut(25));
        form.add(new JLabel("Email"));
        JTextField email = UITheme.field("Email");
        email.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        form.add(email);
        form.add(Box.createVerticalStrut(16));
        form.add(new JLabel("Mot de passe"));
        JPasswordField password = passwordField();
        form.add(password);
        form.add(Box.createVerticalStrut(8));
        JLabel forgot = new JLabel("<html><u>Mot de passe oublié ?</u></html>");
        forgot.setAlignmentX(Component.RIGHT_ALIGNMENT);
        form.add(forgot);
        form.add(Box.createVerticalStrut(25));
        JButton login = UITheme.button("Se connecter", true);
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        login.addActionListener(e -> {
            try {
                // POST /api/v1/auth/connexion
                Utilisateur user = GareoContext.getInstance().getApi().connexion(email.getText().trim(), new String(password.getPassword()));
                GareoContext.getInstance().setUtilisateur(user);
                navigate.accept(Router.Screen.SEARCH);
            } catch (ApiClient.ErreurApi ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Connexion impossible", JOptionPane.WARNING_MESSAGE);
            }
        });
        form.add(login);
        form.add(Box.createVerticalStrut(18));
        JButton guest = new JButton("<html><u>Continuer sans compte</u></html>");
        guest.setBorderPainted(false);
        guest.setContentAreaFilled(false);
        guest.addActionListener(e -> navigate.accept(Router.Screen.GUEST));
        guest.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(guest);
    }

    private void buildSignup(java.util.function.Consumer<Router.Screen> navigate) {
        JPanel tabs = tabs();
        form.add(tabs);
        form.add(Box.createVerticalStrut(28));
        JLabel title = UITheme.title("Créer un compte");
        title.setFont(new Font("Century Gothic", Font.BOLD, 32));
        form.add(title);
        form.add(required());
        form.add(Box.createVerticalStrut(18));

        JTextField prenom = UITheme.field("Malek");
        JTextField nom = UITheme.field("Zouch");
        JTextField email = UITheme.field("malek@exemple.fr");
        JTextField telephone = UITheme.field("06 12 34 56 78");
        JPasswordField motDePasse = passwordField();
        JPasswordField confirmation = passwordField();

        JPanel names = new JPanel(new GridLayout(1, 2, 14, 0));
        names.setOpaque(false);
        names.add(labeled("Prénom", prenom));
        names.add(labeled("Nom", nom));
        form.add(names);
        form.add(Box.createVerticalStrut(12));
        form.add(labeled("Email", email));
        form.add(Box.createVerticalStrut(12));
        JPanel contact = new JPanel(new GridLayout(1, 2, 14, 0));
        contact.setOpaque(false);
        contact.add(labeled("Téléphone", telephone));
        contact.add(labeled("Mot de passe", motDePasse));
        form.add(contact);
        form.add(Box.createVerticalStrut(12));
        form.add(labeled("Confirmer le mot de passe", confirmation));
        JLabel match = new JLabel("8 caractères minimum");
        match.setForeground(UITheme.MUTED);
        form.add(match);
        form.add(Box.createVerticalStrut(18));
        JButton signup = UITheme.button("Créer mon compte", true);
        signup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        signup.addActionListener(e -> {
            String mdp = new String(motDePasse.getPassword());
            if (!mdp.equals(new String(confirmation.getPassword()))) {
                JOptionPane.showMessageDialog(this, "Les deux mots de passe sont différents.", "Inscription impossible", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                // POST /api/v1/auth/inscription
                Utilisateur user = GareoContext.getInstance().getApi().inscription(prenom.getText().trim(), nom.getText().trim(),
                        email.getText().trim(), telephone.getText().trim(), mdp);
                GareoContext.getInstance().setUtilisateur(user);
                navigate.accept(Router.Screen.SEARCH);
            } catch (ApiClient.ErreurApi ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Inscription impossible", JOptionPane.WARNING_MESSAGE);
            }
        });
        form.add(signup);
        form.add(Box.createVerticalStrut(14));
        JLabel already = new JLabel("<html>Déjà inscrit ? <u>Se connecter</u></html>");
        already.setAlignmentX(Component.CENTER_ALIGNMENT);
        already.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { showLogin(navigate); }
        });
        form.add(already);
    }

    private JPanel tabs() {
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 9));
        tabs.setBackground(Color.WHITE);
        tabs.setBorder(new EmptyBorder(4, 8, 4, 8));
        tabs.add(loginTab);
        tabs.add(signupTab);
        return tabs;
    }

    private JLabel required() {
        JLabel required = new JLabel("* Champ obligatoire");
        required.setForeground(UITheme.MUTED);
        return required;
    }

    /** Un libellé au-dessus d'un champ de saisie. */
    private JPanel labeled(String label, JComponent field) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(new JLabel(label));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        panel.add(field);
        return panel;
    }

    private JPasswordField passwordField() {
        JPasswordField password = new JPasswordField();
        password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        password.setBackground(UITheme.FIELD);
        password.setBorder(new EmptyBorder(12, 14, 12, 14));
        return password;
    }

    private static class PhotoPanel extends JPanel {
        private final ImageIcon image = UITheme.asset("photos/garage-empty-teal.jpg", 900, 900);
        PhotoPanel() { setLayout(new BorderLayout()); setOpaque(false); }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            int width = getWidth(), height = getHeight();
            double scale = Math.max((double) width / image.getIconWidth(), (double) height / image.getIconHeight());
            int iw = (int) (image.getIconWidth() * scale), ih = (int) (image.getIconHeight() * scale);
            g.drawImage(image.getImage(), (width - iw) / 2, (height - ih) / 2, iw, ih, null);
            g.setColor(new Color(0, 0, 0, 125));
            g.fillRect(0, 0, width, height);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.PLAIN, 42));
            g.drawString("Content de", 55, height - 130);
            g.setColor(UITheme.TEAL);
            g.setFont(new Font("SansSerif", Font.BOLD, 48));
            g.drawString("te revoir.", 55, height - 75);
            g.dispose();
        }
    }
}
