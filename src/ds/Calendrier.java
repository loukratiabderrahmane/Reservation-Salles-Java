package ds;

import java.awt.*;
import java.time.*;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.*;

final class Calendrier extends JPanel {
    private LocalDate selection;
    private YearMonth mois;
    private final JPanel grille = new JPanel(new GridLayout(7,7,2,2));
    private final JComboBox<String> choixMois = new JComboBox<>();
    private final JSpinner annee;
    private boolean navigation;

    Calendrier(LocalDate initiale) {
        super(new BorderLayout(0,8));
        selection = initiale;
        mois = YearMonth.from(initiale);
        for (Month m : Month.values()) choixMois.addItem(m.getDisplayName(TextStyle.FULL, Locale.FRENCH));
        annee = new JSpinner(new SpinnerNumberModel(initiale.getYear(),1000,9999,1));
        annee.setEditor(new JSpinner.NumberEditor(annee,"0000"));
        ((JSpinner.DefaultEditor)annee.getEditor()).getTextField().setEditable(false);
        choixMois.getAccessibleContext().setAccessibleName("Mois");
        annee.getAccessibleContext().setAccessibleName("Année");
        JButton avant = new JButton("‹"), apres = new JButton("›");
        avant.setMargin(new Insets(4,8,4,8)); apres.setMargin(new Insets(4,8,4,8));
        avant.getAccessibleContext().setAccessibleName("Mois précédent"); apres.getAccessibleContext().setAccessibleName("Mois suivant");
        avant.setToolTipText("Mois précédent"); apres.setToolTipText("Mois suivant");
        avant.addActionListener(e -> afficher(mois.minusMonths(1)));
        apres.addActionListener(e -> afficher(mois.plusMonths(1)));
        var nav = new JPanel(new FlowLayout(FlowLayout.CENTER,3,0));
        nav.setOpaque(false);
        nav.add(avant); nav.add(choixMois); nav.add(annee); nav.add(apres);
        add(nav,BorderLayout.NORTH);
        choixMois.addActionListener(e -> naviguer());
        annee.addChangeListener(e -> naviguer());
        grille.setOpaque(false); setOpaque(false);
        add(grille);
        afficher(mois);
    }
    LocalDate date() { return selection; }
    private void naviguer() {
        if (!navigation) afficher(YearMonth.of((int)annee.getValue(),choixMois.getSelectedIndex()+1));
    }
    private void afficher(YearMonth nouveau) {
        if (nouveau.getYear()<1000 || nouveau.getYear()>9999) return;
        mois = nouveau;
        navigation = true;
        choixMois.setSelectedIndex(mois.getMonthValue()-1);
        annee.setValue(mois.getYear());
        navigation = false;
        grille.removeAll();
        for (String nom : new String[]{"Lun","Mar","Mer","Jeu","Ven","Sam","Dim"}) {
            var jour = new JLabel(nom, SwingConstants.CENTER);
            jour.setForeground(Style.SECONDAIRE);
            grille.add(jour);
        }
        int decalage = mois.atDay(1).getDayOfWeek().getValue()-1;
        for (int cellule=0; cellule<42; cellule++) {
            int numero = cellule-decalage+1;
            if (numero<1 || numero>mois.lengthOfMonth()) { grille.add(new JLabel()); continue; }
            LocalDate date = mois.atDay(numero);
            var jour = new JToggleButton(String.valueOf(numero),date.equals(selection));
            jour.setMargin(new Insets(3,3,3,3));
            jour.setPreferredSize(new Dimension(37,32));
            jour.putClientProperty("JButton.buttonType","borderless");
            jour.setBackground(date.equals(selection)?Style.ACCENT:Style.SURFACE);
            if(date.equals(selection)) {
                jour.putClientProperty("JButton.buttonType",null);
                jour.setForeground(Color.WHITE);
            }
            if (date.equals(LocalDate.now())) {
                jour.setBorder(BorderFactory.createLineBorder(Style.ACCENT));
                jour.setToolTipText("Aujourd’hui");
            }
            jour.getAccessibleContext().setAccessibleName(date.toString());
            if (date.equals(selection)) jour.setFont(jour.getFont().deriveFont(Font.BOLD));
            jour.addActionListener(e -> {
                LocalDate ancienne = selection;
                selection = date;
                afficher(mois);
                firePropertyChange("date",ancienne,selection);
                ((JComponent)grille.getComponent(7+decalage+numero-1)).requestFocusInWindow();
            });
            grille.add(jour);
        }
        grille.revalidate(); grille.doLayout(); grille.repaint();
    }
}
