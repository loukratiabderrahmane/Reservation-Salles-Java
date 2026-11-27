package ds;

import java.awt.*;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.Border;

final class Style {
    static final Color ENCRE = new Color(0x172B3A), ACCENT = new Color(0x176B87);
    static final Color FOND = new Color(0xF4F6F9), SURFACE = Color.WHITE, LIGNE = new Color(0xE2E8F0);
    static final Color SECONDAIRE = new Color(0x596B80), SUCCES = new Color(0x15803D);
    static final Color ALTERNE = new Color(0xF9FBFC);
    static final Color ATTENTION = new Color(0xA45009), ERREUR = new Color(0xB91C1C);
    static final Color NAV_ACTIVE = new Color(0x284757), NAV_TEXTE = new Color(0xD3DEE6);
    static final int PETIT=8, ESPACE=16, BORD=24, LIGNE_TABLE=40;
    static final int PAGE=25, SECTION=17, CHIFFRE=30;

    static void installer() {
        Locale.setDefault(Locale.Category.DISPLAY,Locale.FRENCH);
        JComponent.setDefaultLocale(Locale.FRENCH);
        System.setProperty("flatlaf.useNativeLibrary","false");
        try { UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf"); }
        catch (ReflectiveOperationException | UnsupportedLookAndFeelException ignore) {
            // Les sources peuvent aussi être lancées avec le thème Swing du JDK.
        }
        Font police = new Font("Segoe UI", Font.PLAIN, 14);
        if (!police.getFamily().equalsIgnoreCase("Segoe UI")) police = new Font(Font.SANS_SERIF,Font.PLAIN,14);
        UIManager.put("defaultFont", police);
        UIManager.put("Label.foreground",ENCRE);
        UIManager.put("Panel.background", FOND);
        UIManager.put("Component.focusColor", ACCENT);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Button.arc", 5);
        UIManager.put("Button.background",SURFACE);
        UIManager.put("Button.margin",new Insets(6,12,6,12));
        UIManager.put("Button.disabledText",SECONDAIRE);
        UIManager.put("Button.borderColor", LIGNE);
        UIManager.put("Component.arc", 5);
        UIManager.put("Component.borderColor", new Color(0xBFCCD5));
        UIManager.put("TableHeader.background", new Color(0xF1F5F8));
        UIManager.put("TableHeader.foreground",SECONDAIRE);
        UIManager.put("TableHeader.height",36);
        UIManager.put("Table.cellMargins",new Insets(0,8,0,8));
        UIManager.put("TableHeader.cellMargins",new Insets(0,8,0,8));
        UIManager.put("ToggleButton.selectedBackground", ACCENT);
        UIManager.put("ToggleButton.selectedForeground", Color.WHITE);
        UIManager.put("Table.selectionBackground", new Color(0xD8EAF0));
        UIManager.put("Table.selectionForeground", ENCRE);
        UIManager.put("Table.alternateRowColor", ALTERNE);
        UIManager.put("OptionPane.okButtonText","Valider");
        UIManager.put("OptionPane.yesButtonText", "Oui");
        UIManager.put("OptionPane.noButtonText", "Non");
        UIManager.put("OptionPane.cancelButtonText", "Annuler");
    }
    static Border marge(int v, int h) { return BorderFactory.createEmptyBorder(v,h,v,h); }
    static JLabel titre(String texte, int taille) {
        var label = new JLabel(texte);
        label.setFont(label.getFont().deriveFont(Font.BOLD, (float)taille));
        label.setForeground(ENCRE);
        return label;
    }
    static JPanel carte(LayoutManager layout) {
        var panel = new JPanel(layout);
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LIGNE), marge(14,16)));
        return panel;
    }
    static void principal(JButton bouton) {
        bouton.setForeground(Color.WHITE);
        bouton.setBackground(ACCENT);
        bouton.setFont(bouton.getFont().deriveFont(Font.BOLD));
    }
    static JLabel secondaire(String texte) {
        var label = new JLabel(texte);
        label.setForeground(SECONDAIRE);
        label.setFont(label.getFont().deriveFont(12f));
        return label;
    }
    static JPanel ligne(int alignement) {
        var ligne=new JPanel(new FlowLayout(alignement,6,0));
        ligne.setOpaque(false);
        return ligne;
    }
    static JPanel colonne() {
        var p=new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setOpaque(false);
        return p;
    }
    static void empiler(JPanel p,JComponent c,int espace) {
        if (espace>0) p.add(Box.createVerticalStrut(espace));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE,c.getPreferredSize().height));
        p.add(c);
    }
    // Pictogrammes vectoriels monochromes de navigation.
    static Icon icone(String nom,Color couleur,int taille) {
        return new Icon() {
            public int getIconWidth(){return taille;}
            public int getIconHeight(){return taille;}
            public void paintIcon(Component c,Graphics dessin,int x,int y) {
                var g=(Graphics2D)dessin.create();
                try {
                    g.translate(x,y); g.scale(taille/24.0,taille/24.0);
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(couleur); g.setStroke(new BasicStroke(1.7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                    switch(nom) {
                        case "Tableau de bord" -> { for(int a:new int[]{3,13}) for(int b:new int[]{3,13}) g.drawRoundRect(a,b,7,7,2,2); }
                        case "Salles" -> {g.drawRect(5,3,14,18);g.drawLine(9,20,9,6);g.fillOval(14,12,2,2);}
                        case "Actualiser" -> {g.drawArc(4,4,16,16,38,290);g.drawLine(19,3,19,8);g.drawLine(19,8,14,8);}
                        default -> {g.drawRoundRect(3,5,18,16,3,3);g.drawLine(3,10,21,10);g.drawLine(8,3,8,7);g.drawLine(16,3,16,7);g.fillRect(7,14,3,3);}
                    }
                } finally {g.dispose();}
            }
        };
    }
    static JPanel champ(String texte, JComponent controle) {
        var panel = new JPanel(new BorderLayout(0,4));
        panel.setOpaque(false);
        JLabel label = new JLabel(texte);
        label.setLabelFor(controle);
        label.setForeground(SECONDAIRE);
        panel.add(label, BorderLayout.NORTH);
        panel.add(controle);
        return panel;
    }
}
