import java.awt.*;
import java.util.Scanner;

public class R2D2TextToSpeech {
    /*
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

        while (compteur < texte.length()) {
            double[] sonSymbole = sonDuSymbole(texte.charAt(compteur));

            for (int i = 0; i < sonSymbole.length; i++)
                son[pointDepart + i] = sonSymbole[i];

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

            // Vérifie si le caractère est une une ponctuation
        else if (PONCTUATION.contains(String.valueOf(symbole)))
            return DUREE_PONCTUATION_MS;

            // Vérifie si le caractère est un tout autre caractère
        else if (ALPHABET.contains(String.valueOf(symbole)))
            return DUREE_CONSONNE_CHIFFRE_MS;

            // Si aucun cas n'est vrai, alors c'est un espace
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
     * Génère un signal sinusoïde votre texte al pur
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

    private static void essais(){
        Scanner myscan = new Scanner(System.in);
        String texte;
        String texte2 = "aaaaa";
        String texte3 = "bbbbb";
        char caractere = 'u';
        String answer;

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

    // Permet de dessiner un trait affecté par le son
    private static void animation(String texte) {
        StdDraw.setScale(-50, 50);
        // Le double buffering permet d'ajouter à StdDraw
        // l'option de mettre pause ou de play, fait pour l'animation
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
                        (int) (255 * (1 - ratio)), (int) (255 * (1 - ratio)));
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