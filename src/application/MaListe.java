package application;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashSet;

import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

/** Liste des danses en attente (sauvegardée dans ma_liste.txt) et son écran. */
public final class MaListe {
	private static final LinkedHashSet<String> titres = new LinkedHashSet<>();
	static boolean ecranActif = false;
	static int page = 0;
	private static final ArrayList<Bouton> controles = new ArrayList<>();
	private static Text titre;

	private static File fichier() {
		return Diagnostic.fichierEcriture("ma_liste.txt");
	}

	static void charger() {
		if (!fichier().exists()) {
			return;
		}
		try {
			for (String ligne : Files.readAllLines(fichier().toPath(), StandardCharsets.UTF_8)) {
				String t = ligne.replace("\uFEFF", "").trim();
				if (!t.isEmpty()) {
					titres.add(t);
				}
			}
		} catch (IOException e) {
			MainDanse.afficherErreur("Impossible de lire " + fichier() + " : " + e);
		}
	}

	private static void sauvegarder() {
		try {
			Files.write(fichier().toPath(), titres, StandardCharsets.UTF_8);
		} catch (IOException e) {
			MainDanse.afficherErreur("Impossible d'enregistrer la liste : " + e);
		}
	}

	static boolean contient(Danse d) {
		return titres.contains(d.titreMusique);
	}

	static void ajouter(Danse d) {
		if (titres.add(d.titreMusique)) {
			sauvegarder();
		}
	}

	static void retirer(Danse d) {
		if (titres.remove(d.titreMusique)) {
			sauvegarder();
		}
	}

	/** Les danses de la liste présentes dans la bibliothèque (les autres restent dans le fichier). */
	static ArrayList<Danse> danses() {
		ArrayList<Danse> resultat = new ArrayList<>();
		for (String t : titres) {
			Danse d = VariableUtile.danses.get(t);
			if (d != null) {
				resultat.add(d);
			}
		}
		return resultat;
	}

	private static int nbPages() {
		return Math.max(1, (int) Math.ceil(danses().size() / 6.0));
	}

	static void texte() {
		int n = danses().size();
		VariableUtile.textPage.setText(n == 0 ? "Liste vide" : n + " danse(s) - Page " + (page + 1) + "/" + nbPages());
	}

	static void changerPage(int sens) {
		page = Math.floorMod(page + sens, nbPages());
		afficher();
	}

	private static Bouton controle(double x, double y, String nom, String libelle, Runnable action) {
		Bouton b = new Bouton(VariableUtile.px * x, VariableUtile.py * y, VariableUtile.px * 7.4,
				VariableUtile.py * 12.4, 22, nom);
		b.setLabel(libelle);
		b.cadre.setOnMouseReleased(me -> action.run());
		controles.add(b);
		return b;
	}

	static void ouvrir() {
		VariableUtile.cacherMenuPrincipal();
		ecranActif = true;
		page = 0;
		afficher();
	}

	private static void fermer() {
		cacher();
		ecranActif = false;
		MainDanse.genererBoutonsDanse(true);
		VariableUtile.genererTextPage();
		VariableUtile.afficherMenuPrincipal();
	}

	static void afficher() {
		if (titre == null) {
			controle(2, 3.2, "Quitter", "Retour", MaListe::fermer);
			controle(4.2, 47.5, "Précédent", "Précédent", () -> changerPage(-1));
			controle(76, 47.5, "Suivant", "Suivant", () -> changerPage(1));
			titre = new Text(0, VariableUtile.py * 11, "Ma liste");
			titre.setFont(Theme.police(VariableUtile.py * 5));
			titre.setWrappingWidth(VariableUtile.largeurFenetre);
			titre.setTextAlignment(TextAlignment.CENTER);
			titre.setFill(Color.WHITE);
			titre.setEffect(Theme.lueur(Theme.CYAN, 0.8, 18));
			titre.setMouseTransparent(true);
			VariableUtile.root.getChildren().add(titre);
		}
		page = Math.min(page, nbPages() - 1);
		Theme.afficherFond(true);
		MainDanse.genererBoutonsDanse(true);
		controles.get(0).setVisible(true);
		controles.get(1).setVisible(nbPages() > 1);
		controles.get(2).setVisible(nbPages() > 1);
		titre.setVisible(true);
		VariableUtile.textPage.setVisible(true);
		texte();
	}

	static void cacher() {
		for (Bouton b : controles) {
			b.setVisible(false);
		}
		if (titre != null) {
			titre.setVisible(false);
		}
	}
}
