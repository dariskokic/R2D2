/*
    Auteurs : Daris KOKIC & Noah Faouz
    Groupe : 12 - A2
 */

import java.awt.*;
import java.util.Scanner;

public class R2D2TextToSpeech {
    /*
    Hypothèse d'optimisation :
    Le code pour la fréquence pourrait être amélioré avec un Hashmap
    capable de mémoriser quelles lettres on déjà été lus, et si une
    lettre a déjà été lu, alors on la mémorise avec comme valeur sa fréquence.
     */

    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;
    private static final String ALPHABET = "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'" +
            "iîïjklmnoôöpqrstuùvwxyz0123456789.;?";
    private static final double FREQUENCY_STEP = (FMAX - FMIN) / ALPHABET.length();
    private static final String VOYELLES = "AÀEÉÈIOUYaàâeéèiîïoôuùy";
    private static final String PONCTUATION = ",;:.?!" ;

    private static final int DUREE_VOYELLE_MS = 100;
    private static final int DUREE_CONSONNE_CHIFFRE_MS = 50;
    private static final int PAUSE_ENTRE_LETTRES_MS = 5;
    private static final int DUREE_ESPACE_MS = 50;
    private static final int DUREE_PONCTUATION_MS = 150;
    private static final int DUREE_SILENCE_FINAL_MS = 200;

    /**
     * Permet d'appeler les fonctions nécessaires
     */
    void main() {
        essais();
    }

    /**
     * Traduit la chaine fournie en entrée en
     * un tableau d'échantillons représentant le signal audio
     * @param texte le texte à lire
     * @return le tableau des échantillons du signal audio
     */
    private static double[] sonDuTexte(String texte) {
        long dureeMs = dureeDuTexteMs(texte);
        int nbEchantillons = (int) (dureeMs * StdAudio.SAMPLE_RATE / 1000);
        int nbEchantillonsPause =
                PAUSE_ENTRE_LETTRES_MS * StdAudio.SAMPLE_RATE / 1000;
        double[] son = new double[nbEchantillons];

        int compteur = 0;
        int pointDepart = 0;

        // Boucle à travers chaque caractère de la chaine
        while (compteur < texte.length()) {
            double[] sonSymbole = sonDuSymbole(texte.charAt(compteur));

            // Boucle à travers les échantillons du son du caractère
            for (int i = 0; i < sonSymbole.length; i++)
                son[pointDepart + i] = sonSymbole[i];

            // Permet également de placer un silence entre chaque lettre
            pointDepart += sonSymbole.length + nbEchantillonsPause;
            compteur++;
        }

        return son;
    }

    /**
     * Génère le signal audio associé à un symbole 'prononçable'
     * @param symbole
     * @return le tableau des échantillons du signal audio
     */
    private static double[] sonDuSymbole(char symbole) {
        return sinus(frequence(symbole), dureeSymboleMs(symbole));
    }

    /**
     * Calcule la durée audio du symbole en paramètre
     * @param symbole
     * @return durée en ms
     */
    private static int dureeSymboleMs(char symbole) {
        // Vérifie si le caractère est une voyelle
        if (VOYELLES.contains(String.valueOf(symbole)))
            return DUREE_VOYELLE_MS;

        // Vérifie si le caractère est une ponctuation
        else if (PONCTUATION.contains(String.valueOf(symbole)))
            return DUREE_PONCTUATION_MS;

        // Vérifie si le caractère est une consonne ou un chiffre
        else if (ALPHABET.contains(String.valueOf(symbole)))
            return DUREE_CONSONNE_CHIFFRE_MS;

        // Si nul n'est vrai, alors c'est un espace
        else
            return DUREE_ESPACE_MS;
    }

    /**
     * Calcule la durée audio du texte en paramètre
     * @param texte
     * @return durée en ms
     */
    private static int dureeDuTexteMs(String texte) {
        char[] chaine = texte.toCharArray();
        int temps = 0;
        for (char c : chaine)
            temps += dureeSymboleMs(c) + PAUSE_ENTRE_LETTRES_MS;

        return temps + DUREE_SILENCE_FINAL_MS;
    }

    /**
     * Calcule la fréquence de la sinusoïde associée au symbole
     * en paramètre.
     * @param symbole
     * @return fréquence associée au symbole, 0 si pas prononçable.
     */
    private static double frequence(char symbole) {
        // Le "-3" évite d'atteindre la ponctuation
        for (int i = 0; i < ALPHABET.length() - 3; i++){
            if (symbole == ALPHABET.toCharArray()[i])
                return FREQUENCY_STEP * i + FMIN;
        }
        return 0;
    }

    /**
     * Génère un signal sinusoïdal storé dans un tableau
     * @param frequence
     * @param dureeMs
     * @return tableau des échantillons
     */
    private static double[] sinus(double frequence, int dureeMs) {
        int nbEchantillion = (dureeMs *
                StdAudio.SAMPLE_RATE) / 1000;

        double[] sinus = new double[nbEchantillion];

        for (int i = 0; i < nbEchantillion; i++)
            sinus[i] = 0.5 * Math.sin(2 * Math.PI * frequence *
                    i / StdAudio.SAMPLE_RATE);
        return sinus;
    }

    /**
     * Permet d'essayer le code en demandant à l'utilisateur d'y mettre
     * une entrée qui sera traduit en un son qui peut être enregistré
     */
    private static void essais(){
        Scanner myscan = new Scanner(System.in);
        String texte;
        String texte2 = "aaaaa";
        String texte3 = "bbbbb";
        String answer;
        char caractere = 'u';

        System.out.println("Durée du symbole " + caractere + " : " +
                dureeSymboleMs(caractere) + "ms");
        System.out.println("Durée d'un texte de 5 voyelles : " +
                dureeDuTexteMs(texte2) + "ms");
        System.out.println("Durée d'un texte de 5 consonnes : " +
                dureeDuTexteMs(texte3) + "ms");

        System.out.println("Veuillez rentrer un texte qui sera transcrit");
        texte = myscan.nextLine();
        System.out.println("Durée du texte: " + dureeDuTexteMs(texte) + "ms");

        // La fonction animation joue le son directement
        animation(texte);

        System.out.println("Voudriez vous sauvegarder l'audio? oui/non");
        answer = myscan.next();

        if (answer.equals("oui")) {
            System.out.println("Quelle nom voulez vous lui donner?");
            answer = myscan.next();
            System.out.println("Quelle type utiliser? .wav/.au/.aif");
            answer += myscan.next();
            StdAudio.save(answer, sonDuTexte(texte));
            System.out.println("Merci d'avoir essayé R2D2");
        }
        else
            System.out.println("Merci tout de même d'avoir essayé R2D2");
    }

    /*************************************
     * Méthodes pour l'animation de R2D2 *
     *************************************/

// Vous définirez ici les méthodes nécessaires pour l'animation de R2D2

/*
 * C'est une classe créée à partir de zéro
 * et utilisée dans des TP précédents.
 * Créer une classe donne une meilleure lisibilité et nous permet
 * d'en apprendre grandement plus sur la programmation orientée objet.
 * Elle prend comme valeur une position en X et Y
 * qui est ici la position horizontale et verticale.
 */

    public static class Position {
        /**
         * Champ qui permet de stocker des variables X et Y
         */
        double x;
        double y;

        /**
         * Constructeur qui renvoie les données du champs
         * @param x longueur
         * @param y hauteur
         */
        Position(double x, double y){
            this.x = x;
            this.y = y;
        }

        /**
         * Dessine un carré d'une couleur, taille et remplissage choisie
         * @param color la couleur choisie pour le carré
         * @param size la taille choisie pour le carré
         * @param filled si on la veut remplie ou non
         */
        void drawSquare(Color color, double size, boolean filled){
            StdDraw.setPenColor(color);
            if (filled)
                StdDraw.filledSquare(x, y, size);
            else
                StdDraw.square(x, y, size);
        }

        /**
         * Dessine un cercle d'une couleur, taille et remplissage choisie
         * @param color la couleur choisie pour le cercle
         * @param radius le rayon choisi pour le cercle
         * @param filled si on la veut remplie ou non
         */
        void drawCircle(Color color, double radius, boolean filled){
            StdDraw.setPenColor(color);
            if (filled)
                StdDraw.filledCircle(x, y, radius);
            else
                StdDraw.circle(x, y, radius);
        }

        /**
         * Dessine un texte d'une couleur et un texte choisi
         * @param color la couleur choisie pour le texte
         * @param input le texte que l'on veut écrire
         */
        void drawText(Color color, String input){
            StdDraw.setPenColor(color);
            StdDraw.text(x, y, input);
        }
    }


    /**
     * Produit une animation synchronisé avec le son produit de R2D2
     * @param texte l'entrée de l'utilisateur
     */
    private static void animation(String texte) {
        StdDraw.setScale(-50, 50);
        // Le double buffering permet d'afficher une image
        // que lorsque StdDraw.show(); est utilisé
        StdDraw.enableDoubleBuffering();
        Position oeilPos = new Position(0, 0); // Positions des formes
        Position textPos = new Position(0, 40); // Position du texte

        for (int i = 0; i < texte.length(); i++) {
            char symbole = texte.charAt(i);
            double freq = frequence(symbole);
            double taille = dureeSymboleMs(symbole) / 10.0;

            StdDraw.clear(); // Nettoie après chaque image
            textPos.drawText(Color.black, texte.substring(0, i + 1));

            // Dessine un cercle lorsqu'un son est joué
            if (freq > 0) {
                double ratio = (freq - FMIN) / (FMAX - FMIN);
                Color couleur = new Color((int) (255 * ratio), 0,
                        (int) (255 * (1 - ratio)), 255);
                oeilPos.drawCircle(couleur, taille, true);
            }

            // Dessine un carré lorsque aucun son n'est joué
            else
                oeilPos.drawSquare(Color.gray, taille, true);

            StdDraw.show();

            StdAudio.play(sonDuSymbole(symbole)); // Joue le son du symbole
            StdDraw.pause(PAUSE_ENTRE_LETTRES_MS);
        }
    }
}