package application;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

/** Fenêtres superposées : menu du clic droit, détails d'une danse, proposition de fin. */
public final class Fenetres {
	private static Group courante;
	private static Runnable surEchap;

	/** Teinte d'ambiance en cours, à la luminosité voulue. */
	private static Color ton(double saturation, double luminosite) {
		Color c = Theme.ambianceProperty().get();
		return Color.hsb(c.getHue(), Math.min(c.getSaturation(), saturation), luminosite);
	}

	/** Assombrit un fond jusqu'à ce que le texte blanc soit bien lisible (contraste 5:1 au moins). */
	private static Color lisible(Color c) {
		while (1.05 / (0.2126 * lineaire(c.getRed()) + 0.7152 * lineaire(c.getGreen())
				+ 0.0722 * lineaire(c.getBlue()) + 0.05) < 5) {
			c = c.deriveColor(0, 1, 0.92, 1);
		}
		return c;
	}

	private static double lineaire(double v) {
		return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
	}

	static boolean ouverte() {
		return courante != null;
	}

	static void echap() {
		surEchap.run();
	}

	static void fermer() {
		if (courante != null) {
			VariableUtile.root.getChildren().remove(courante);
			courante = null;
			VariableUtile.scene.setCursor(Cursor.DEFAULT);
		}
	}

	/** Nouvelle fenêtre : un voile plein écran bloque les clics vers le menu situé derrière. */
	private static Group ouvrir(double opacite, Runnable echap) {
		fermer();
		courante = new Group();
		surEchap = echap;
		Rectangle voile = new Rectangle(VariableUtile.scene.getWidth() * 2, VariableUtile.scene.getHeight() * 2,
				ton(0.8, 0.08).deriveColor(0, 1, 1, opacite));
		courante.getChildren().add(voile);
		VariableUtile.root.getChildren().add(courante);
		return courante;
	}

	private static Rectangle panneau(double x, double y, double l, double h) {
		Rectangle r = new Rectangle(x, y, l, h);
		r.setArcWidth(30);
		r.setArcHeight(30);
		r.setFill(ton(0.75, 0.16));
		r.setStroke(ton(0.8, 1));
		r.setStrokeWidth(2);
		r.setEffect(Theme.lueur(ton(0.8, 1), 0.5, 24));
		return r;
	}

	private static Text ecrire(Group g, double x, double y, double taille, Color couleur, String s) {
		Text t = new Text(x, y, s);
		t.setTextOrigin(VPos.CENTER);
		t.setFont(Theme.police(taille));
		t.setFill(couleur);
		t.setMouseTransparent(true);
		g.getChildren().add(t);
		return t;
	}

	/** Petit bouton arrondi avec un texte centré. */
	private static Group pastille(Group g, double x, double y, double l, double h, String libelle, Color teinte,
			Runnable action) {
		Rectangle r = new Rectangle(x, y, l, h);
		r.setArcWidth(h);
		r.setArcHeight(h);
		r.setStroke(teinte);
		r.setStrokeWidth(2);
		Color repos = lisible(teinte.deriveColor(0, 1, 0.6, 1));
		Color survol = lisible(teinte);
		r.setFill(repos);
		Group b = new Group(r);
		Text t = ecrire(b, 0, y + h / 2, h * 0.4, Color.WHITE, libelle);
		t.setX(x + (l - t.getLayoutBounds().getWidth()) / 2);
		b.setCursor(Cursor.HAND);
		b.setOnMouseEntered(e -> r.setFill(survol));
		b.setOnMouseExited(e -> r.setFill(repos));
		b.setOnMouseClicked(e -> {
			if (e.getButton() == MouseButton.PRIMARY) {
				action.run();
			}
		});
		g.getChildren().add(b);
		return b;
	}

	private static void basculerListe(Danse d) {
		if (MaListe.contient(d)) {
			MaListe.retirer(d);
		} else {
			MaListe.ajouter(d);
		}
		if (MaListe.ecranActif) {
			MaListe.afficher();
			if (courante != null) {
				courante.toFront();
			}
		}
	}

	static void menuContextuel(Danse d, double x, double y) {
		Group g = ouvrir(0.15, Fenetres::fermer);
		g.getChildren().get(0).setOnMousePressed(e -> fermer());
		double l = VariableUtile.px * 14, h = VariableUtile.py * 5.5, m = h * 0.2;
		x = Math.min(x, VariableUtile.scene.getWidth() - l - 2 * m);
		y = Math.min(y, VariableUtile.scene.getHeight() - 2 * h - 3 * m);
		g.getChildren().add(panneau(x, y, l + 2 * m, 2 * h + 3 * m));
		pastille(g, x + m, y + m, l, h, MaListe.contient(d) ? "Retirer de la liste" : "Ajouter à la liste", ton(0.85, 1),
				() -> {
					fermer();
					basculerListe(d);
				});
		pastille(g, x + m, y + 2 * m + h, l, h, "Détails", ton(0.85, 1), () -> details(d));
	}

	private static boolean estUnStyle(Genre genre) {
		return genre != Genre.Solo && genre != Genre.Duo && genre != Genre.Trio && genre != Genre.Quatuor
				&& genre != Genre.Quintette;
	}

	private static String nomStyle(Genre genre) {
		return genre == Genre.RandB ? "R&B" : genre == Genre.Folklore ? "Folk" : genre.name();
	}

	private static String niveau(int n) {
		return n == 1 ? "Faible" : n == 2 ? "Modérée" : "Élevée";
	}

	static void details(Danse d) {
		Group g = ouvrir(0.75, Fenetres::fermer);
		double px = VariableUtile.px, py = VariableUtile.py;
		g.getChildren().add(panneau(px * 14, py * 7, px * 72, py * 84));
		pastille(g, px * 80, py * 9, px * 4, py * 6, "✕", Color.web("#ff4f6d"), Fenetres::fermer);

		ecrire(g, px * 17, py * 13, py * 4.2, Color.WHITE, d.titreMusique).setWrappingWidth(px * 61);
		ImageView image = new ImageView();
		image.setX(px * 17);
		image.setY(py * 20);
		image.setFitWidth(px * 19);
		image.setFitHeight(px * 19);
		image.setPreserveRatio(true);
		g.getChildren().add(image);
		d.importerImagesAsync(() -> image.setImage(d.imageDanse1));

		double taille = py * 2.4, y = py * 24, h = py * 4.6;
		String[] infos = { "Version : " + (d.version == null ? "inconnue" : d.version.getNomComplet()),
				"Unlimited : " + (d.unlimited ? "oui" : "non"), "Intensité : " + niveau(d.intensite),
				"Technique : " + niveau(d.technique) };
		for (int i = 0; i < infos.length; i++) {
			ecrire(g, px * 17, py * 62 + i * py * 4.5, taille, Color.WHITE, infos[i]);
		}

		// Colonnes : artistes puis styles, chaque ligne précédée de son bouton
		ecrire(g, px * 40, py * 21, taille, ton(0.35, 1), "Artistes");
		int rang = 0;
		for (String artiste : d.artistes) {
			if (artiste == null || rang >= 5) {
				continue;
			}
			double ligne = y + rang++ * h * 1.1;
			pastille(g, px * 40, ligne, px * 13, h, "Danses de l'artiste", ton(0.85, 1), () -> voirArtiste(artiste));
			ecrire(g, px * 54.5, ligne + h / 2, taille, Color.WHITE, artiste);
		}
		double debutStyles = y + Math.max(1, rang) * h * 1.1 + py * 4;
		ecrire(g, px * 40, debutStyles - py * 2, taille, ton(0.35, 1), "Styles");
		int n = 0;
		for (Genre genre : d.genres) {
			if (!estUnStyle(genre)) {
				continue;
			}
			// deux styles par ligne
			double x = px * (40 + (n % 2) * 22);
			double ligne = debutStyles + (n++ / 2) * h * 1.1;
			pastille(g, x, ligne, px * 13, h, "Danses de ce style", ton(0.85, 1), () -> voirStyle(genre));
			ecrire(g, x + px * 14.5, ligne + h / 2, taille, Color.WHITE, nomStyle(genre));
		}

		String libelle = MaListe.contient(d) ? "Retirer de ma liste" : "Ajouter à ma liste";
		pastille(g, px * 66, py * 81, px * 17, py * 6.5, libelle, ton(0.85, 1), () -> {
			basculerListe(d);
			details(d);
		});
	}

	/** Quitte les écrans en cours et remet tous les filtres à zéro. */
	private static void reinitialiserFiltres() {
		fermer();
		if (MaListe.ecranActif) {
			MaListe.cacher();
			MaListe.ecranActif = false;
		}
		if (VariableUtile.modeSelection) {
			VariableUtile.modeSelection = false;
			VariableUtile.cacherEcranSelection();
			VariableUtile.genererBoutonSuggestion(true);
		}
		VariableUtile.boutonsFiltres.forEach(Bouton::validerBouton);
		if (VariableUtile.listeVersions != null) {
			VariableUtile.listeVersions.reinitialiser();
		}
		VariableUtile.versionFiltre = null;
		VariableUtile.barreRecherche.text.setText("");
	}

	private static void voirArtiste(String artiste) {
		reinitialiserFiltres();
		VariableUtile.barreRecherche.text.setText(artiste);
		VariableUtile.main.validerFiltre();
	}

	private static void voirStyle(Genre genre) {
		reinitialiserFiltres();
		for (Bouton b : VariableUtile.boutonsFiltres) {
			if (b.genre != null && b.genre != genre) {
				b.invaliderBouton();
			}
		}
		VariableUtile.main.validerFiltre();
	}

	// ------------------------------------------------------------------ proposition

	/** Titre sans la mention « alternative » ou « alternative x » finale. */
	static String titreDeBase(String titre) {
		return titre.replaceAll("(?i)[\\s_\\-(\\[]*alternative(\\s*\\d+)?\\s*[)\\]]?\\s*$", "").trim().toLowerCase();
	}

	/** Appelé à la fin d'une danse : une fois sur cinq, propose une danse proche. */
	static boolean proposerApres(Danse finie) {
		if (Math.random() >= 0.2) {
			return false;
		}
		List<Danse> artiste = new ArrayList<>(), version = new ArrayList<>(), style = new ArrayList<>();
		String base = titreDeBase(finie.titreMusique);
		for (Danse d : VariableUtile.danses.values()) {
			if (titreDeBase(d.titreMusique).equals(base) || !VariableUtile.fichierVideo(d).exists()) {
				continue;
			}
			if (d.artistes.stream().anyMatch(a -> a != null && finie.artistes.contains(a))) {
				artiste.add(d);
			}
			if (finie.version != null && d.version == finie.version) {
				version.add(d);
			}
			if (d.genres.stream().anyMatch(s -> estUnStyle(s) && finie.genres.contains(s))) {
				style.add(d);
			}
		}
		// même artiste : 70 % des cas s'il en existe ; sinon version ou style à parts égales
		List<Danse> choix;
		String raison;
		boolean autres = !version.isEmpty() || !style.isEmpty();
		if (!artiste.isEmpty() && (!autres || Math.random() < 0.7)) {
			choix = artiste;
			raison = "Du même artiste";
		} else if (!version.isEmpty() && (style.isEmpty() || Math.random() < 0.5)) {
			choix = version;
			raison = "De la même version";
		} else if (!style.isEmpty()) {
			choix = style;
			raison = "Dans le même style";
		} else {
			return false;
		}
		Collections.shuffle(choix);
		montrerProposition(choix.get(0), raison);
		return true;
	}

	private static void montrerProposition(Danse d, String raison) {
		VariableUtile.lecteurVLCJ.arreter();
		VariableUtile.lecteurVLCJ.imageView.setVisible(false);
		VariableUtile.lecteurVLCJ.estEnPleinEcran = false;
		VariableUtile.videoEnCours = false;
		VariableUtile.primaryStage.setFullScreen(false);
		VariableUtile.scene.setCursor(Cursor.DEFAULT);
		VariableUtile.cacherBarreAction();
		Theme.afficherFond(true);
		Runnable quitter = () -> {
			fermer();
			VariableUtile.quitterDanse();
		};
		Group g = ouvrir(0.55, quitter);
		double px = VariableUtile.px, py = VariableUtile.py;
		g.getChildren().add(panneau(px * 35, py * 10, px * 30, py * 76));
		Text t = ecrire(g, px * 35, py * 19, py * 3.4, Color.WHITE, raison);
		t.setX(px * 50 - t.getLayoutBounds().getWidth() / 2);
		pastille(g, px * 60, py * 12, px * 3.5, py * 5, "✕", Color.web("#ff4f6d"), quitter);

		Bouton carte = new Bouton(px * 39, py * 27, px * 22, py * 46, 22, d, false, 0);
		carte.cadre.setOnMouseReleased(me -> {
			if (me.getButton() == MouseButton.PRIMARY) {
				fermer();
				VariableUtile.lancerDepuisMenu(d);
			}
		});
		g.getChildren().add(carte); // déplace la carte dans la fenêtre
		d.importerImagesAsync(carte::rafraichirImage);
	}
}
