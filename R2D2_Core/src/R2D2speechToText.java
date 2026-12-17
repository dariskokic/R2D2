import java.util.Arrays;
import java.util.logging.Logger;

public class R2D2speechToText {

    // Journal utilisé pour afficher le résultat.
    private static final Logger LOGGER =
            Logger.getLogger(R2D2speechToText.class.getName());

    // Fréquence minimale utilisée (en Hz), donnée par le sujet.
    public static final double FMIN = 150.0;

    // Fréquence maximale utilisée (en Hz), donnée par le sujet.
    public static final double FMAX = 3000.0;

    // Même alphabet que dans R2D2TextToSpeech
    public static final String ALPHABET =
            "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'"
                    + "iîïjklmnoôöpqrstuùvwxyz0123456789.;?";

    // Écart de fréquence (en Hz) entre deux symboles consécutifs.
    public static final double FREQUENCY_STEP =
            (FMAX - FMIN) / ALPHABET.length();

    // Nombre de symboles de fin d'alphabet jamais prononcés.
    public static final int NB_SYMBOLES_NON_PRONONCES = 3;

    // Pause ajoutée après chaque lettre (en ms).
    public static final int PAUSE_ENTRE_LETTRES_MS = 5;

    // Durée du silence d'un espace (en ms).
    public static final int DUREE_ESPACE_MS = 50;

    // Durée du silence d'une ponctuation (en ms).
    public static final int DUREE_PONCTUATION_MS = 150;

    // Durée d'un espace, pause qui suit comprise (en ms).
    public static final int ESPACE_COMPLET_MS =
            DUREE_ESPACE_MS + PAUSE_ENTRE_LETTRES_MS;

    // Durée d'une ponctuation, pause qui suit comprise (en ms).
    public static final int PONCTUATION_COMPLETE_MS =
            DUREE_PONCTUATION_MS + PAUSE_ENTRE_LETTRES_MS;

    // Reste de silence (en ms) à partir duquel on lit un espace.
    public static final double SEUIL_ESPACE_MS = ESPACE_COMPLET_MS / 2.0;

    // Reste de silence (en ms) à partir duquel on lit une ponctuation.
    public static final double SEUIL_PONCTUATION_MS =
            (ESPACE_COMPLET_MS + PONCTUATION_COMPLETE_MS) / 2.0;

    // Valeur en dessous de laquelle un échantillon est considéré nul.
    public static final double EPS = 1e-4;

    // Nombre d'échantillons nuls d'affilée qui forment un vrai silence.
    public static final int SILENCE_MIN = 100;

    // Pas du balayage rapide des fréquences (en Hz).
    public static final double PAS_BALAYAGE_GROSSIER = 10.0;

    // Pas du balayage précis des fréquences (en Hz).
    public static final double PAS_BALAYAGE_FIN = 0.5;

    /**
     * Point d'entrée : lit le fichier audio, le décode et affiche le texte.
     *
     * @param args fichier audio à décoder (facultatif, "dARIS.wav" par
     *             défaut)
     */
    public static void main(String[] args) {
        String fichier = choisirFichier(args);
        double[] signal = StdAudio.read(fichier);

        double[][] parties = decouper(signal);
        String resultat = decoder(signal, parties);

        LOGGER.info(resultat);
    }

    /**
     * Choisit le fichier à décoder.
     *
     * @param args arguments de la ligne de commande
     * @return le premier argument s'il existe, sinon le fichier d'exemple
     */
    private static String choisirFichier(String[] args) {
        return args.length > 0 ? args[0] : "dARIS.wav";
    }

    /**
     * Découpe le signal en parties successives : son, silence, son...
     *
     * @param signal échantillons du fichier audio
     * @return un tableau de parties {debut, fin} (fin exclue), en
     *         échantillons
     */
    public static double[][] decouper(double[] signal) {
        double[][] parties = creerTableauParties(signal.length);
        int nb = 0;
        int position = 0;

        while (position < signal.length) {
            int finSon = trouverFinDuSon(signal, position);
            nb = ajouterPartie(parties, nb, position, finSon);

            int finSilence = trouverFinDuSilence(signal, finSon);
            nb = ajouterPartie(parties, nb, finSon, finSilence);

            position = finSilence;
        }
        return Arrays.copyOf(parties, nb);
    }

    /**
     * Crée un tableau assez grand pour contenir toutes les parties.
     *
     * @param tailleSignal nombre d'échantillons du signal
     * @return un tableau de lignes vides
     */
    private static double[][] creerTableauParties(int tailleSignal) {
        return new double[2 * (tailleSignal / SILENCE_MIN + 1)][];
    }

    /**
     * Indique si un échantillon est sonore.
     *
     * @param echantillon valeur de l'échantillon
     * @return vrai s'il n'est pas (quasi) nul
     */
    private static boolean estSonore(double echantillon) {
        return Math.abs(echantillon) > EPS;
    }

    /**
     * Cherche la fin du son qui commence à une position donnée.
     *
     * <p>Une sinusoïde passe par 0 de temps en temps : on attend donc
     * {@code SILENCE_MIN} zéros d'affilée avant de conclure.
     *
     * @param signal échantillons du fichier audio
     * @param debut  indice de début du son
     * @return l'indice qui suit le dernier échantillon non nul du son
     */
    private static int trouverFinDuSon(double[] signal, int debut) {
        int fin = debut;
        int zeros = 0;
        int i = debut;

        while (i < signal.length && zeros < SILENCE_MIN) {
            if (estSonore(signal[i])) {
                fin = i + 1;
                zeros = 0;
            } else {
                zeros++;
            }
            i++;
        }
        return fin;
    }

    /**
     * Cherche la fin du silence qui commence à une position donnée.
     *
     * @param signal échantillons du fichier audio
     * @param debut  indice de début du silence
     * @return l'indice du prochain échantillon non nul
     */
    private static int trouverFinDuSilence(double[] signal, int debut) {
        int i = debut;
        while (i < signal.length && !estSonore(signal[i])) {
            i++;
        }
        return i;
    }

    /**
     * Ajoute une partie au tableau si elle n'est pas vide.
     *
     * @param parties tableau des parties
     * @param nb      nombre de parties déjà ajoutées
     * @param debut   début de la partie (en échantillons)
     * @param fin     fin de la partie, exclue (en échantillons)
     * @return le nouveau nombre de parties
     */
    private static int ajouterPartie(double[][] parties, int nb,
                                     int debut, int fin) {
        if (fin > debut) {
            parties[nb] = new double[]{debut, fin};
            return nb + 1;
        }
        return nb;
    }

    /**
     * Calcule l'angle de la sinusoïde pour un échantillon donné.
     *
     * @param indexRelatif position de l'échantillon depuis le début du son
     * @param frequence    fréquence testée (en Hz)
     * @return l'angle en radians
     */
    private static double angleDe(int indexRelatif, double frequence) {
        double t = indexRelatif / (double) StdAudio.SAMPLE_RATE;
        return 2.0 * Math.PI * frequence * t;
    }

    /**
     * Calcule la longueur d'un vecteur du plan.
     *
     * @param a première coordonnée
     * @param b seconde coordonnée
     * @return la norme du vecteur (a, b)
     */
    private static double norme(double a, double b) {
        return Math.sqrt(a * a + b * b);
    }

    /**
     * Calcule le score de présence d'une fréquence (fonction du sujet).
     *
     * @param echantillons échantillons du fichier audio
     * @param debut        indice de début (inclus)
     * @param fin          indice de fin (exclu)
     * @param frequence    fréquence testée (en Hz)
     * @return le score : plus il est grand, plus la fréquence est présente
     */
    private static double scoreFrequence(double[] echantillons,
                                         int debut, int fin,
                                         double frequence) {
        double sommeCos = 0.0;
        double sommeSin = 0.0;

        for (int i = debut; i < fin; i++) {
            double angle = angleDe(i - debut, frequence);
            sommeCos += echantillons[i] * Math.cos(angle);
            sommeSin += echantillons[i] * Math.sin(angle);
        }
        return norme(sommeCos, sommeSin) / (fin - debut);
    }

    /**
     * Balaie une plage de fréquences et retourne la meilleure.
     *
     * @param signal    échantillons du fichier audio
     * @param debut     indice de début du son (inclus)
     * @param fin       indice de fin du son (exclu)
     * @param depart    première fréquence testée (en Hz)
     * @param arrivee   dernière fréquence testée (en Hz)
     * @param pas       écart entre deux fréquences testées (en Hz)
     * @param reference fréquence à battre, gardée si personne ne la dépasse
     * @return la fréquence qui a le meilleur score
     */
    private static double meilleureFrequence(double[] signal,
                                             int debut, int fin,
                                             double depart, double arrivee,
                                             double pas, double reference) {
        double meilleure = reference;
        double scoreMax = scoreFrequence(signal, debut, fin, reference);

        for (double f = depart; f <= arrivee; f += pas) {
            double score = scoreFrequence(signal, debut, fin, f);
            if (score > scoreMax) {
                scoreMax = score;
                meilleure = f;
            }
        }
        return meilleure;
    }

    /**
     * Balayage rapide sur toute la plage de fréquences.
     *
     * @param signal échantillons du fichier audio
     * @param debut  indice de début du son (inclus)
     * @param fin    indice de fin du son (exclu)
     * @return une fréquence approximative
     */
    private static double balayageGrossier(double[] signal,
                                           int debut, int fin) {
        return meilleureFrequence(signal, debut, fin, FMIN, FMAX,
                PAS_BALAYAGE_GROSSIER, FMIN);
    }

    /**
     * Balayage précis autour d'une fréquence candidate.
     *
     * @param signal échantillons du fichier audio
     * @param debut  indice de début du son (inclus)
     * @param fin    indice de fin du son (exclu)
     * @param centre fréquence candidate (en Hz)
     * @return la fréquence affinée
     */
    private static double balayageFin(double[] signal, int debut, int fin,
                                      double centre) {
        double marge = PAS_BALAYAGE_GROSSIER;
        return meilleureFrequence(signal, debut, fin,
                centre - marge, centre + marge,
                PAS_BALAYAGE_FIN, centre);
    }

    /**
     * Trouve la fréquence dominante d'un son, entre FMIN et FMAX.
     *
     * @param signal échantillons du fichier audio
     * @param debut  indice de début du son (inclus)
     * @param fin    indice de fin du son (exclu)
     * @return la fréquence dominante (en Hz)
     */
    public static double frequenceDominante(double[] signal,
                                            int debut, int fin) {
        double approximation = balayageGrossier(signal, debut, fin);
        return balayageFin(signal, debut, fin, approximation);
    }

    /**
     * Retrouve la position dans l'alphabet d'une fréquence.
     *
     * @param frequence fréquence (en Hz)
     * @return l'indice du symbole correspondant
     */
    private static int indexDansAlphabet(double frequence) {
        return (int) Math.round((frequence - FMIN) / FREQUENCY_STEP);
    }

    /**
     * Indique si un symbole de l'alphabet peut être prononcé.
     *
     * @param i indice du symbole dans l'alphabet
     * @return vrai si l'indice est valide et n'est pas un symbole muet
     */
    private static boolean estIndexPrononce(int i) {
        int nbPrononces = ALPHABET.length() - NB_SYMBOLES_NON_PRONONCES;
        return i >= 0 && i < nbPrononces;
    }

    /**
     * Donne le caractère associé à une fréquence.
     *
     * @param frequence fréquence (en Hz)
     * @return le caractère correspondant, ou '?' si la fréquence est
     *         invalide
     */
    public static char caractere(double frequence) {
        int i = indexDansAlphabet(frequence);
        if (!estIndexPrononce(i)) {
            return '?';
        }
        return ALPHABET.charAt(i);
    }

    /**
     * Indique si le silence restant ressemble à une ponctuation.
     *
     * @param resteMs silence restant à traduire (en ms)
     * @return vrai s'il est plus proche d'une ponctuation que d'un espace
     */
    private static boolean ressembleAPonctuation(double resteMs) {
        return resteMs > SEUIL_PONCTUATION_MS;
    }

    /**
     * Indique s'il reste assez de silence pour contenir un symbole.
     *
     * @param resteMs silence restant à traduire (en ms)
     * @return vrai s'il reste au moins un espace à lire
     */
    private static boolean resteUnSymbole(double resteMs) {
        return resteMs > SEUIL_ESPACE_MS;
    }

    /**
     * Traduit un silence en espaces ou en ponctuation.
     *
     * <p>Le silence contient d'abord la pause qui suit la lettre, puis
     * {@code ESPACE_COMPLET_MS} par espace ou
     * {@code PONCTUATION_COMPLETE_MS} par ponctuation.
     *
     * @param dureeMs durée du silence (en ms)
     * @return les espaces et points correspondants (un point est utilisé
     *         pour toute ponctuation, car on ne sait pas laquelle)
     */
    public static String silenceEnTexte(double dureeMs) {
        double reste = dureeMs - PAUSE_ENTRE_LETTRES_MS;
        StringBuilder texte = new StringBuilder();

        while (resteUnSymbole(reste)) {
            if (ressembleAPonctuation(reste)) {
                texte.append(".");
                reste -= PONCTUATION_COMPLETE_MS;
            } else {
                texte.append(" ");
                reste -= ESPACE_COMPLET_MS;
            }
        }
        return texte.toString();
    }

    /**
     * Calcule la durée d'une partie du signal.
     *
     * @param debut début de la partie (en échantillons)
     * @param fin   fin de la partie, exclue (en échantillons)
     * @return la durée en millisecondes
     */
    private static double dureeEnMs(int debut, int fin) {
        return (fin - debut) * 1000.0 / StdAudio.SAMPLE_RATE;
    }

    /**
     * Indique si une partie est un son (les sons sont aux indices pairs).
     *
     * @param indexPartie indice de la partie
     * @return vrai si c'est un son, faux si c'est un silence
     */
    private static boolean estUnSon(int indexPartie) {
        return indexPartie % 2 == 0;
    }

    /**
     * Indique si une partie est la dernière du signal.
     *
     * @param indexPartie indice de la partie
     * @param parties     toutes les parties du signal
     * @return vrai s'il s'agit de la dernière partie
     */
    private static boolean estDernierePartie(int indexPartie,
                                             double[][] parties) {
        return indexPartie == parties.length - 1;
    }

    /**
     * Décode un son en une lettre.
     *
     * @param signal échantillons du fichier audio
     * @param debut  indice de début du son (inclus)
     * @param fin    indice de fin du son (exclu)
     * @return le caractère correspondant
     */
    private static char decoderSon(double[] signal, int debut, int fin) {
        return caractere(frequenceDominante(signal, debut, fin));
    }

    /**
     * Décode un silence en espaces ou en ponctuation.
     *
     * @param debut début du silence (en échantillons)
     * @param fin   fin du silence, exclue (en échantillons)
     * @return le texte correspondant
     */
    private static String decoderSilence(int debut, int fin) {
        return silenceEnTexte(dureeEnMs(debut, fin));
    }

    /**
     * Décode tout le signal : chaque son devient une lettre, chaque silence
     * un espace ou une ponctuation.
     *
     * @param signal  échantillons du fichier audio
     * @param parties parties du signal, obtenues avec {@link #decouper}
     * @return le texte décodé
     */
    public static String decoder(double[] signal, double[][] parties) {
        StringBuilder resultat = new StringBuilder();

        for (int p = 0; p < parties.length; p++) {
            int debut = (int) parties[p][0];
            int fin = (int) parties[p][1];

            if (estUnSon(p)) {
                resultat.append(decoderSon(signal, debut, fin));
            } else if (!estDernierePartie(p, parties)) {
                // Le dernier silence (fin de fichier) est ignoré
                resultat.append(decoderSilence(debut, fin));
            }
        }
        return resultat.toString();
    }
}
