package ds;

import ds.Response.*;
import static ds.Request.Action.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

public final class InterfaceSwing extends JFrame {
    private final JPanel contenu=new JPanel(new BorderLayout(8,8));
    private final JLabel etat=new JLabel(" ");
    private final JLabel enService=Style.titre("0",30), confirmees=Style.titre("0",30), annulees=Style.titre("0",30);
    private final JTable agenda=new JTable();
    private final JPanel listeAgenda=new JPanel(new CardLayout());
    private final JTable table=new JTable(), sallesTable=new JTable();
    private final String[] colonnes={"N°","Utilisateur","Salle","Date","Début","Fin","Motif","Statut"};
    private final JTextField recherche=new JTextField(18);
    private ArrayList<Reservation> reservations=new ArrayList<>();
    private ArrayList<Salle> salles=new ArrayList<>();
    private ReservationClient client;
    private Utilisateur utilisateur;
    private boolean occupe;
    private JButton raccourciAgenda;
    private final JLabel erreurConnexion=Style.secondaire(" ");
    private final JLabel titrePage=Style.titre("",Style.PAGE), compteur=Style.secondaire("");
    private final java.util.Map<JButton,java.util.function.BooleanSupplier> conditions=new java.util.HashMap<>();

    public InterfaceSwing() {
        super("Réservation de salles");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        etat.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1,0,0,0,Style.LIGNE),Style.marge(4,16)));
        etat.setFont(etat.getFont().deriveFont(12f)); etat.setForeground(Style.SECONDAIRE);
        table.getSelectionModel().addListSelectionListener(e -> actualiserActions());
        sallesTable.getSelectionModel().addListSelectionListener(e -> actualiserActions());
        add(contenu); add(etat,BorderLayout.SOUTH);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { deconnecter(); }
        });
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
            public void changedUpdate(DocumentEvent e) { filtrer(); }
        });
        connexion();
    }
    private void deconnecter() {
        if (client!=null) try { client.close(); } catch (IOException ignore) { }
        client=null; utilisateur=null;
    }
    private void connexion() {
        deconnecter();
        contenu.removeAll();
        var email=new JTextField(22);
        var mdp=new JPasswordField(22);
        var hote=new JTextField(System.getenv().getOrDefault("DS_SERVER_HOST","127.0.0.1"));
        conditions.clear(); erreurConnexion.setText(" "); erreurConnexion.setForeground(Style.ERREUR);
        etat.setText("Hors connexion");
        contenu.setBorder(Style.marge(20,24));
        var panel=Style.colonne();
        Style.empiler(panel,Style.titre("Connexion",Style.PAGE),0);
        Style.empiler(panel,Style.champ("Adresse du serveur",hote),16);
        Style.empiler(panel,Style.champ("Adresse e-mail",email),12);
        Style.empiler(panel,Style.champ("Mot de passe",mdp),12);
        Style.empiler(panel,erreurConnexion,8);
        JButton entrer=bouton("Se connecter",()->{
            String adresse=hote.getText().strip(), identifiant=email.getText().strip();
            char[] secret=mdp.getPassword();
            executer(()->{
                ReservationClient nouveau=new ReservationClient(adresse,5000);
                try {
                    Response r=verifier(nouveau.envoyer(LOGIN,identifiant,new String(secret)));
                    return new Session(nouveau,r.utilisateur());
                } catch (Exception e) { nouveau.close(); throw e; }
                finally { Arrays.fill(secret,'\0'); }
            },s->{
                client=s.client(); utilisateur=s.utilisateur();
                tableauDeBord(); actualiser();
            });
        });
        Style.principal(entrer); Style.empiler(panel,entrer,4);
        var carte=Style.carte(new BorderLayout()); carte.add(panel);
        var marque=Style.titre("Réservation de salles",Style.SECTION);
        marque.setIcon(Style.icone("Réservations",Style.ACCENT,22)); marque.setIconTextGap(8);
        contenu.add(marque,BorderLayout.NORTH); contenu.add(carte);
        getRootPane().setDefaultButton(entrer);
        setMinimumSize(new Dimension(380,410)); pack();
        setSize(Math.max(420,getWidth()),getHeight()); setLocationRelativeTo(null);
        contenu.revalidate(); contenu.repaint();
    }
    private record Session(ReservationClient client, Utilisateur utilisateur) {}
    private record Donnees(ArrayList<Salle> salles,ArrayList<Reservation> reservations) {}

    private void tableauDeBord() {
        contenu.removeAll(); getRootPane().setDefaultButton(null);
        contenu.setBorder(null); conditions.clear();
        var pages=new JPanel(new CardLayout());
        pages.add(vueSynthese(),"Tableau de bord");
        pages.add(vueSalles(),"Salles"); pages.add(vueReservations(),"Réservations");
        var lateral=Style.colonne(); lateral.setOpaque(true); lateral.setBackground(Style.ENCRE);
        lateral.setBorder(Style.marge(24,12)); lateral.setPreferredSize(new Dimension(206,0));
        var marque=Style.titre("Réservation de salles",17); marque.setForeground(Color.WHITE);
        marque.setBorder(Style.marge(0,8));
        Style.empiler(lateral,marque,0); lateral.add(Box.createVerticalStrut(32));
        var groupe=new ButtonGroup();
        for(String nom:new String[]{"Tableau de bord","Salles","Réservations"}) {
            var lien=new JToggleButton(nom,Style.icone(nom,Color.WHITE,18));
            lien.setHorizontalAlignment(SwingConstants.LEFT); lien.setIconTextGap(12);
            lien.setFocusPainted(true); lien.setForeground(Style.NAV_TEXTE); lien.setBackground(Style.ENCRE);
            lien.setMargin(new Insets(10,12,10,12));
            lien.putClientProperty("JButton.buttonType","borderless");
            lien.putClientProperty("FlatLaf.style","selectedBackground: #304e60; selectedForeground: #ffffff; hoverBackground: #264354; focusedBackground: #264354");
            groupe.add(lien); Style.empiler(lateral,lien,4);
            lien.addActionListener(e->{((CardLayout)pages.getLayout()).show(pages,nom); titrePage.setText(nom);});
            if (nom.equals("Tableau de bord")) lien.doClick();
        }
        lateral.add(Box.createVerticalGlue());
        var identite=Style.titre(utilisateur.nom(),15); identite.setForeground(Color.WHITE); identite.setToolTipText(utilisateur.nom());
        var role=Style.secondaire(utilisateur.admin()?"Administrateur":"Utilisateur"); role.setForeground(Style.NAV_TEXTE);
        Style.empiler(lateral,new JSeparator(),8); Style.empiler(lateral,identite,16); Style.empiler(lateral,role,4);
        var quitter=bouton("Déconnexion",this::connexion); Style.empiler(lateral,quitter,12);
        var corps=new JPanel(new BorderLayout(0,16)); corps.setBorder(Style.marge(20,24));
        var tete=new JPanel(new BorderLayout(8,0)); tete.add(titrePage);
        var rafraichir=bouton("Actualiser",this::actualiser); rafraichir.setIcon(Style.icone("Actualiser",Style.SECONDAIRE,16));
        tete.add(rafraichir,BorderLayout.EAST);
        corps.add(tete,BorderLayout.NORTH); corps.add(pages);
        contenu.add(lateral,BorderLayout.WEST); contenu.add(corps);
        reservations.clear(); salles.clear(); recherche.setText(""); afficher();
        var ecran=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(850,ecran.width),Math.min(530,ecran.height)));
        setSize(Math.min(1150,ecran.width),Math.min(720,ecran.height)); setLocationRelativeTo(null);
        contenu.revalidate(); contenu.repaint();
    }
    private JButton nouvelleReservation() {
        var b=bouton("Nouvelle réservation",()->editerReservation(null)); Style.principal(b);
        conditions.put(b,()->salles.stream().anyMatch(Salle::disponible)); return b;
    }
    private JPanel vueSynthese() {
        var synthese=new JPanel(new BorderLayout(0,16));
        var chiffres=new JPanel(new GridLayout(1,3,12,0));
        chiffres.add(indicateur("Salles en service",enService));
        chiffres.add(indicateur("Réservations confirmées",confirmees));
        chiffres.add(indicateur("Réservations annulées",annulees));
        synthese.add(chiffres,BorderLayout.NORTH);
        var planning=Style.carte(new BorderLayout(0,12));
        var tete=new JPanel(new BorderLayout()); tete.setOpaque(false);
        tete.add(Style.titre(utilisateur.admin()?"Prochaines réservations":"Mes prochaines réservations",Style.SECTION));
        raccourciAgenda=nouvelleReservation();
        tete.add(raccourciAgenda,BorderLayout.EAST); planning.add(tete,BorderLayout.NORTH);
        listeAgenda.removeAll(); listeAgenda.add(new JScrollPane(agenda),"table");
        var vide=new JPanel(new GridBagLayout()); vide.setBackground(Style.SURFACE);
        var pile=Style.colonne();
        Style.empiler(pile,Style.titre("Aucune réservation à venir",17),0);
        Style.empiler(pile,nouvelleReservation(),12); vide.add(pile);
        listeAgenda.add(vide,"vide"); planning.add(listeAgenda); synthese.add(planning); return synthese;
    }
    private JButton avecSelection(String texte,JTable cible,Runnable action,boolean activeSeulement) {
        var b=bouton(texte,action);
        conditions.put(b,()->{
            int vue=cible.getSelectedRow();
            if(vue<0) return false;
            return !activeSeulement || "CONFIRMEE".equals(cible.getValueAt(vue,7));
        });
        return b;
    }
    private void actualiserActions() {
        conditions.forEach((b,test)->b.setEnabled(!occupe && test.getAsBoolean()));
    }
    private JPanel vueSalles() {
        var catalogue=Style.carte(new BorderLayout(0,12));
        var tete=new JPanel(new BorderLayout()); tete.setOpaque(false);
        tete.add(Style.titre("Catalogue des salles",Style.SECTION));
        if(utilisateur.admin()){
            var ajouter=bouton("Ajouter une salle",()->editerSalle(null)); Style.principal(ajouter); tete.add(ajouter,BorderLayout.EAST);
            var actions=Style.ligne(FlowLayout.LEFT);
            actions.add(avecSelection("Modifier la salle",sallesTable,()->salleSelectionnee(this::editerSalle),false));
            var supprimer=avecSelection("Supprimer la salle",sallesTable,()->salleSelectionnee(s->{
                if(confirmer("Supprimer la salle "+s.nom()+" ?")) changer(SUPPRIMER_SALLE,""+s.id());
            }),false);
            supprimer.setForeground(Style.ERREUR); actions.add(supprimer); catalogue.add(actions,BorderLayout.SOUTH);
        }
        catalogue.add(tete,BorderLayout.NORTH); catalogue.add(new JScrollPane(sallesTable)); return catalogue;
    }
    private JPanel vueReservations() {
        var page=new JPanel(new BorderLayout(0,12));
        var gestion=Style.carte(new BorderLayout(0,12));
        var outils=new JPanel(new BorderLayout(8,0)); outils.setOpaque(false);
        var filtre=Style.ligne(FlowLayout.LEFT);
        recherche.putClientProperty("JTextField.placeholderText","Rechercher dans la liste");
        recherche.getAccessibleContext().setAccessibleName("Rechercher une réservation");
        filtre.add(recherche); filtre.add(compteur);
        outils.add(filtre); outils.add(nouvelleReservation(),BorderLayout.EAST);
        gestion.add(outils,BorderLayout.NORTH); gestion.add(new JScrollPane(table));
        var edition=Style.ligne(FlowLayout.LEFT);
        edition.add(avecSelection("Modifier",table,()->selection(this::editerReservation),true));
        var annuler=avecSelection("Annuler",table,()->selection(r->retirer(r,false)),true);
        annuler.setForeground(Style.ATTENTION); edition.add(annuler);
        var supprimer=avecSelection("Supprimer",table,()->selection(r->retirer(r,true)),false);
        supprimer.setForeground(Style.ERREUR); edition.add(supprimer);
        gestion.add(edition,BorderLayout.SOUTH); page.add(gestion);
        var fichiers=Style.carte(new BorderLayout(8,0));
        fichiers.add(Style.titre("Fichiers",16),BorderLayout.WEST);
        var commandes=Style.ligne(FlowLayout.RIGHT);
        commandes.add(bouton("Exporter CSV",()->fichier("csv")));
        commandes.add(bouton("Sauvegarder",()->fichier("bin")));
        commandes.add(bouton("Relire une sauvegarde",()->fichier("lire")));
        fichiers.add(commandes); page.add(fichiers,BorderLayout.SOUTH); return page;
    }
    private static Response verifier(Response r) {
        if (!r.succes()) throw new IllegalArgumentException(r.message());
        return r;
    }
    private Donnees charger() throws IOException {
        return new Donnees(verifier(client.envoyer(SALLES)).salles(),verifier(client.envoyer(RESERVATIONS)).reservations());
    }
    private void recevoir(Donnees d) { salles=d.salles(); reservations=d.reservations(); afficher(); }
    private void actualiser() { executer(this::charger,this::recevoir); }
    private void changer(Request.Action action,String... args) {
        executer(()->verifier(client.envoyer(action,args)),rep->{ etat.setText(rep.message()); actualiser(); });
    }
    private void afficher() {
        modele(table,colonnes,reservations.stream().map(Reservation::ligne).toArray(Object[][]::new));
        modele(sallesTable,new String[]{"N°","Salle","Type","Capacité","En service"},
                salles.stream().map(s->new Object[]{s.id(),s.nom(),s.type(),s.capacite(),s.disponible()?"Oui":"Non"}).toArray(Object[][]::new));
        filtrer();
        long actives=reservations.stream().filter(r->r.statut().equals("CONFIRMEE")).count();
        enService.setText(salles.stream().filter(Salle::disponible).count()+" / "+salles.size());
        confirmees.setText(String.valueOf(actives)); annulees.setText(String.valueOf(reservations.size()-actives));
        var maintenant=java.time.LocalDateTime.now();
        Object[][] prochaines=reservations.stream().filter(r->r.statut().equals("CONFIRMEE"))
                .filter(r->java.time.LocalDateTime.of(LocalDate.parse(r.date()),java.time.LocalTime.parse(r.fin())).isAfter(maintenant))
                .map(r->new Object[]{r.date(),r.debut()+" – "+r.fin(),r.salle(),r.motif(),r.utilisateur()})
                .toArray(Object[][]::new);
        modele(agenda,new String[]{"Date","Horaire","Salle","Motif","Utilisateur"},prochaines);
        raccourciAgenda.setVisible(prochaines.length>0);
        ((CardLayout)listeAgenda.getLayout()).show(listeAgenda,prochaines.length==0?"vide":"table");
    }
    private static JPanel indicateur(String libelle,JLabel valeur) {
        var carte=Style.carte(new BorderLayout(0,6)); valeur.setForeground(Style.ACCENT);
        carte.add(valeur,BorderLayout.NORTH); carte.add(Style.secondaire(libelle)); return carte;
    }
    private static void modele(JTable t,String[] titres,Object[][] lignes) {
        t.setModel(new DefaultTableModel(lignes,titres) {
            @Override public boolean isCellEditable(int l,int c) { return false; }
        });
        t.setRowHeight(Style.LIGNE_TABLE); t.setFillsViewportHeight(true); t.setShowGrid(false);
        t.setShowHorizontalLines(true); t.setGridColor(Style.LIGNE);
        t.getTableHeader().setReorderingAllowed(false);
        t.setAutoCreateRowSorter(true);
        if ("N°".equals(titres[0]) && t.getRowSorter() instanceof TableRowSorter<?> tri) {
            java.util.Comparator<Object> nombres=java.util.Comparator.comparingInt(v->((Number)v).intValue());
            tri.setComparator(0,nombres);
            if (titres.length==5) tri.setComparator(3,nombres);
        }
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] largeurs=titres.length==8 ? new int[]{42,115,100,93,57,57,210,100}
                : "N°".equals(titres[0]) ? new int[]{52,200,160,88,130} : new int[]{100,125,125,210,130};
        for(int i=0;i<titres.length;i++) t.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable grille,Object v,boolean selection,boolean focus,int row,int col) {
                super.getTableCellRendererComponent(grille,v,selection,focus,row,col);
                setBorder(Style.marge(0,8));
                setBackground(selection?grille.getSelectionBackground():(row%2==0?Style.SURFACE:Style.ALTERNE));
                String valeur=String.valueOf(v);
                String colonne=grille.getColumnName(col);
                boolean statut=colonne.equals("Statut") || colonne.equals("En service");
                if(statut){
                    String texte=switch(valeur){case "CONFIRMEE"->"Confirmée";case "ANNULEE"->"Annulée";case "Oui"->"En service";default->"Hors service";};
                    setText("●  "+texte);
                    setForeground(valeur.equals("CONFIRMEE")||valeur.equals("Oui")?Style.SUCCES:Style.ATTENTION);
                } else {setForeground(selection?grille.getSelectionForeground():Style.ENCRE);}
                setToolTipText(statut?getText():valeur);
                return this;
            }
        });
    }
    private void filtrer() {
        if (table.getRowSorter() instanceof TableRowSorter<?> tri)
            tri.setRowFilter(RowFilter.regexFilter("(?iu)"+Pattern.quote(recherche.getText())));
        int n=table.getRowCount();
        int total=table.getModel().getRowCount();
        String nombre=recherche.getText().isEmpty()?String.valueOf(total):n+" sur "+total;
        compteur.setText(nombre+(total>1?" réservations":" réservation"));
        actualiserActions();
    }
    private void selection(Consumer<Reservation> f) {
        int i=table.getSelectedRow();
        if (i<0) message("Sélectionnez une réservation dans le tableau.");
        else f.accept(reservations.get(table.convertRowIndexToModel(i)));
    }
    private void salleSelectionnee(Consumer<Salle> f) {
        int i=sallesTable.getSelectedRow();
        if (i<0) message("Sélectionnez une salle dans le tableau.");
        else f.accept(salles.get(sallesTable.convertRowIndexToModel(i)));
    }
    private void retirer(Reservation r,boolean supprimer) {
        if (confirmer((supprimer?"Supprimer définitivement":"Annuler")+" la réservation n°"+r.id()+" ?"))
            changer(supprimer?SUPPRIMER:ANNULER,""+r.id());
    }
    private void editerReservation(Reservation r) {
        if (r!=null && r.statut().equals("ANNULEE")) { message("Cette réservation est annulée."); return; }
        if (salles.stream().noneMatch(Salle::disponible)) { message("Aucune salle en service."); return; }
        var saisie=new FormulaireReservation(this,salles,r).saisir();
        if (saisie==null) return;
        String salle=String.valueOf(saisie.salle().id());
        String date=saisie.date().toString(), debut=saisie.debut().toString(), fin=saisie.fin().toString();
        if (r==null) changer(AJOUTER,salle,date,debut,fin,saisie.motif());
        else changer(MODIFIER,""+r.id(),salle,date,debut,fin,saisie.motif());
    }
    private void editerSalle(Salle s) {
        var nom=new JTextField(s==null?"":s.nom(),20);
        var type=new JTextField(s==null?"":s.type());
        var capacite=new JSpinner(new SpinnerNumberModel(s==null?12:s.capacite(),1,Integer.MAX_VALUE,1));
        var dispo=new JCheckBox("En service",s==null || s.disponible());
        if (!dialogue(s==null?"Nouvelle salle":"Modifier la salle",formulaire(new String[]{"Nom","Type","Capacité","Disponibilité"},nom,type,capacite,dispo))) return;
        if (s==null) changer(AJOUTER_SALLE,nom.getText(),type.getText(),capacite.getValue().toString(),""+dispo.isSelected());
        else changer(MODIFIER_SALLE,""+s.id(),nom.getText(),type.getText(),capacite.getValue().toString(),""+dispo.isSelected());
    }
    private void fichier(String mode) {
        var choix=new JFileChooser(".");
        choix.setDialogTitle(switch(mode){case "csv"->"Exporter les réservations";case "bin"->"Sauvegarder les réservations";default->"Relire une sauvegarde";});
        choix.setApproveButtonText(mode.equals("lire")?"Ouvrir":"Enregistrer");
        boolean lire=mode.equals("lire");
        choix.setSelectedFile(new java.io.File("reservations."+(lire?"bin":mode)));
        if ((lire?choix.showOpenDialog(this):choix.showSaveDialog(this))!=JFileChooser.APPROVE_OPTION) return;
        Path chemin=choix.getSelectedFile().toPath();
        if (!lire && Files.exists(chemin) && !confirmer("Remplacer le fichier existant ?")) return;
        if (lire) {
            executer(()->operationFichier("LECTURE_BINAIRE",()->Fichiers.relire(chemin)),lignes->{
                JTable copie=new JTable();
                modele(copie,colonnes,lignes.stream().map(Reservation::ligne).toArray(Object[][]::new));
                var vue=new JScrollPane(copie); vue.setPreferredSize(new Dimension(780,280));
                JOptionPane.showMessageDialog(this,vue,"Sauvegarde • "+lignes.size()+" réservation(s)",JOptionPane.PLAIN_MESSAGE);
            });
        } else {
            var copie=new ArrayList<>(reservations);
            executer(()->operationFichier(mode.equals("csv")?"EXPORT_CSV":"SAUVEGARDE_BINAIRE",()->{
                if (mode.equals("csv")) Fichiers.exporter(chemin,copie); else Fichiers.sauvegarder(chemin,copie);
                return chemin;
            }),p->message(copie.size()+" réservation(s) enregistrée(s) dans "+p.toAbsolutePath()));
        }
    }
    private <T> T operationFichier(String operation,Callable<T> travail) throws Exception {
        String acteur=utilisateur.nom()+" #"+utilisateur.id();
        String resultat="OK";
        try { return travail.call(); }
        catch (Exception e) { resultat="ÉCHEC - "+e.getMessage(); throw e; }
        finally {
            try { Fichiers.journal(Path.of("logs.txt"),acteur,operation,resultat); }
            catch (IOException e) { System.err.println("Journal inaccessible : "+e.getMessage()); }
        }
    }
    private <T> void executer(Callable<T> travail, Consumer<T> fin) {
        if (occupe) return;
        occupe=true; activerActions(contenu,false);
        erreurConnexion.setText(" ");
        etat.setText(utilisateur==null?"Connexion au serveur…":"Traitement en cours…");
        new SwingWorker<T,Void>() {
            @Override protected T doInBackground() throws Exception { return travail.call(); }
            @Override protected void done() {
                occupe=false; activerActions(contenu,true); actualiserActions(); etat.setText(utilisateur==null?"Hors connexion":"Prêt");
                if (!isDisplayable()) {
                    try { if (get() instanceof Session s) s.client().close(); }
                    catch (Exception ignore) { }
                    return;
                }
                try { fin.accept(get()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                catch (ExecutionException e) {
                    Throwable cause=e.getCause();
                    String detail=cause instanceof java.net.ConnectException?"Serveur inaccessible. Vérifiez l’adresse et le port 5000.":cause.getMessage();
                    if(utilisateur==null) {erreurConnexion.setText(detail); erreurConnexion.setToolTipText(detail);}
                    else JOptionPane.showMessageDialog(InterfaceSwing.this,detail,"Opération impossible",JOptionPane.ERROR_MESSAGE);
                    if (client!=null && client.ferme()) connexion();
                }
            }
        }.execute();
    }
    private static void activerActions(Container parent,boolean activer) {
        for (Component c:parent.getComponents()) {
            if (c instanceof JButton b && b.getClientProperty("actionDS")!=null) b.setEnabled(activer);
            if (c instanceof Container enfant) activerActions(enfant,activer);
        }
    }
    private void message(String texte) { JOptionPane.showMessageDialog(this,texte,"Réservation de salles",JOptionPane.INFORMATION_MESSAGE); }
    private boolean confirmer(String texte) { return JOptionPane.showConfirmDialog(this,texte,"Confirmation",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION; }
    private boolean dialogue(String titre,JPanel p) {
        return JOptionPane.showConfirmDialog(this,p,titre,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION;
    }
    private static JPanel formulaire(String[] noms,JComponent... champs) {
        var p=Style.colonne(); p.setBorder(Style.marge(8,8));
        for (int i=0;i<noms.length;i++) Style.empiler(p,Style.champ(noms[i],champs[i]),i==0?0:12);
        return p;
    }
    private static JButton bouton(String label,Runnable action) {
        var b=new JButton(label); b.putClientProperty("actionDS",true);
        b.addActionListener(e->action.run()); return b;
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->{ Style.installer(); new InterfaceSwing().setVisible(true); });
    }
}
