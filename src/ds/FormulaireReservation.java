package ds;

import ds.Response.Reservation;
import ds.Response.Salle;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.event.*;

final class FormulaireReservation extends JDialog {
    record Saisie(Salle salle, LocalDate date, LocalTime debut, LocalTime fin, String motif) {}
    private Saisie resultat;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM uuuu",Locale.FRENCH);

    private static final class Heure extends JPanel {
        private final JComboBox<String> heures = nombres(24);
        private final JComboBox<String> minutes = nombres(60);
        Heure(LocalTime valeur, String label) {
            super(new FlowLayout(FlowLayout.LEADING,0,0));
            setOpaque(false);
            heures.setSelectedIndex(valeur.getHour()); minutes.setSelectedIndex(valeur.getMinute());
            heures.getAccessibleContext().setAccessibleName(label+" : heures");
            minutes.getAccessibleContext().setAccessibleName(label+" : minutes");
            add(heures); add(new JLabel(" : ")); add(minutes);
        }
        private static JComboBox<String> nombres(int limite) {
            var liste = new JComboBox<String>();
            liste.putClientProperty("JComponent.minimumWidth",54);
            liste.setPrototypeDisplayValue("00 ");
            for (int i=0; i<limite; i++) liste.addItem(String.format(Locale.ROOT,"%02d",i));
            liste.setMaximumRowCount(12);
            return liste;
        }
        LocalTime valeur() { return LocalTime.of(heures.getSelectedIndex(),minutes.getSelectedIndex()); }
        void surChangement(Runnable action) {
            heures.addActionListener(e -> action.run()); minutes.addActionListener(e -> action.run());
        }
    }

    FormulaireReservation(JFrame parent, List<Salle> salles, Reservation reservation) {
        super(parent,reservation==null?"Nouvelle réservation":"Modifier la réservation",true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var choix = new JComboBox<>(salles.stream().filter(Salle::disponible).toArray(Salle[]::new));
        choix.setPreferredSize(new Dimension(280,choix.getPreferredSize().height));
        choix.setToolTipText(choix.getSelectedItem()==null?null:choix.getSelectedItem().toString());
        choix.addActionListener(e->choix.setToolTipText(choix.getSelectedItem()==null?null:choix.getSelectedItem().toString()));
        if (reservation!=null) {
            choix.setSelectedIndex(-1);
            salles.stream().filter(s -> s.disponible() && s.id()==reservation.idSalle()).findFirst().ifPresent(choix::setSelectedItem);
        }
        var calendrier = new Calendrier(reservation==null?LocalDate.now():LocalDate.parse(reservation.date()));
        var debut = new Heure(reservation==null?LocalTime.of(9,0):LocalTime.parse(reservation.debut()),"Début");
        var fin = new Heure(reservation==null?LocalTime.of(10,0):LocalTime.parse(reservation.fin()),"Fin");
        var motif = new JTextField(reservation==null?"":reservation.motif(),22);
        var selection = Style.titre(DATE.format(calendrier.date()),16);
        selection.setForeground(Style.ACCENT);
        calendrier.addPropertyChangeListener("date",e -> selection.setText(DATE.format(calendrier.date())));
        var gauche = Style.carte(new BorderLayout(0,16));
        gauche.add(Style.titre("Calendrier",Style.SECTION),BorderLayout.NORTH); gauche.add(calendrier,BorderLayout.CENTER);
        var plages = new JPanel(new GridLayout(1,2,12,0));
        plages.setOpaque(false); plages.add(Style.champ("Début",debut)); plages.add(Style.champ("Fin",fin));
        var champs = Style.colonne();
        Style.empiler(champs,selection,0);
        Style.empiler(champs,Style.champ("Salle",choix),16);
        Style.empiler(champs,plages,12);
        Style.empiler(champs,Style.champ("Motif",motif),12);
        var avertissement = Style.secondaire(" "); avertissement.setForeground(Style.ATTENTION);
        Style.empiler(champs,avertissement,8);
        var droite = Style.carte(new BorderLayout()); droite.add(champs,BorderLayout.NORTH);
        var centre = new JPanel(new GridLayout(1,2,12,0)); centre.add(gauche); centre.add(droite);
        var valider = new JButton(reservation==null?"Réserver":"Enregistrer");
        Style.principal(valider);
        Runnable verifier = () -> {
            String erreur = " ";
            if (choix.getSelectedItem()==null) erreur = "Choisissez une salle en service.";
            else if (!fin.valeur().isAfter(debut.valeur())) erreur = "La fin doit être après le début.";
            else if (motif.getText().isBlank()) erreur = "Renseignez le motif.";
            else if (motif.getText().strip().length()>240) erreur = "Le motif est limité à 240 caractères.";
            avertissement.setText(erreur); valider.setEnabled(erreur.isBlank());
        };
        choix.addActionListener(e -> verifier.run()); debut.surChangement(verifier); fin.surChangement(verifier);
        motif.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { verifier.run(); }
            public void removeUpdate(DocumentEvent e) { verifier.run(); }
            public void changedUpdate(DocumentEvent e) { verifier.run(); }
        });
        valider.addActionListener(e -> {
            resultat = new Saisie((Salle)choix.getSelectedItem(),calendrier.date(),debut.valeur(),fin.valeur(),motif.getText().strip());
            dispose();
        });
        var fermer = new JButton("Annuler"); fermer.addActionListener(e -> dispose());
        var boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0)); boutons.add(fermer); boutons.add(valider);
        var bas = new JPanel(new BorderLayout(8,0)); bas.add(boutons,BorderLayout.EAST);
        var page = new JPanel(new BorderLayout(12,16)); page.setBorder(Style.marge(18,20));
        page.add(Style.titre(getTitle(),Style.PAGE),BorderLayout.NORTH); page.add(centre); page.add(bas,BorderLayout.SOUTH);
        setContentPane(page); getRootPane().setDefaultButton(valider);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        verifier.run(); pack(); setLocationRelativeTo(parent);
    }
    Saisie saisir() { setVisible(true); return resultat; }
}
