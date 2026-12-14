import java.util.Arrays;
import java.util.logging.Logger;

public class R2D2speechToText {

    private static final Logger LOGGER =
            Logger.getLogger(R2D2speechToText.class.getName());

    // Plage de fréquences donnée par le sujet
    public static final double FMIN = 150.0;
    public static final double FMAX = 3000.0;

    // Même alphabet et même pas que dans R2D2TextToSpeech
    public static final String ALPHABET =
            "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'"
                    + "iîïjklmnoôöpqrstuùvwxyz0123456789.;?";
    public static final double FREQUENCY_STEP =
            (FMAX - FMIN) / ALPHABET.length();

    // Les 3 derniers symboles (ponctuation) ne sont jamais prononcés
    public static final int NB_SYMBOLES_NON_PRONONCES = 3;

    // Durées utilisées à la génération du son (en ms)
    public static final int PAUSE_ENTRE_LETTRES_MS = 5;
    public static final int DUREE_ESPACE_MS = 50;
    public static final int DUREE_PONCTUATION_MS = 150;

    // Espace / ponctuation avec la pause qui suit (en ms)
    public static final int ESPACE_COMPLET_MS =
            DUREE_ESPACE_MS + PAUSE_ENTRE_LETTRES_MS;
    public static final int PONCTUATION_COMPLETE_MS =
            DUREE_PONCTUATION_MS + PAUSE_ENTRE_LETTRES_MS;

    // Seuils pour traduire un silence (en ms)
    public static final double SEUIL_ESPACE_MS = ESPACE_COMPLET_MS / 2.0;
    public static final double SEUIL_PONCTUATION_MS =
            (ESPACE_COMPLET_MS + PONCTUATION_COMPLETE_MS) / 2.0;

    // Détection des silences : un silence = 100 échantillons nuls d'affilée
    public static final double EPS = 1e-4;
    public static final int SILENCE_MIN = 100;

    // Pas des deux balayages de fréquence (en Hz)
    public static final double PAS_BALAYAGE_GROSSIER = 10.0;
    public static final double PAS_BALAYAGE_FIN = 0.5;

    public static void main(String[] args) {
        String fichier = choisirFichier(args);
        double[] signal = StdAudio.read(fichier);

        double[][] parties = decouper(signal);
        String resultat = decoder(signal, parties);

        LOGGER.info(resultat);
    }

    // Fichier en argument, sinon l'exemple
    private static String choisirFichier(String[] args) {
        return args.length > 0 ? args[0] : "dARIS.wav";
    }

    // Découpe le signal en parties {debut, fin} : son, silence, son...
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

    // Tableau assez grand pour toutes les parties
    private static double[][] creerTableauParties(int tailleSignal) {
        return new double[2 * (tailleSignal / SILENCE_MIN + 1)][];
    }

    // Vrai si l'échantillon n'est pas (quasi) nul
    private static boolean estSonore(double echantillon) {
        return Math.abs(echantillon) > EPS;
    }

    // Retourne la fin du son qui commence en 'debut'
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

    // Retourne la fin du silence qui commence en 'debut'
    private static int trouverFinDuSilence(double[] signal, int debut) {
        int i = debut;
        while (i < signal.length && !estSonore(signal[i])) {
            i++;
        }
        return i;
    }

    // Ajoute la partie si elle n'est pas vide, retourne le nouveau total
    private static int ajouterPartie(double[][] parties, int nb,
                                     int debut, int fin) {
        if (fin > debut) {
            parties[nb] = new double[]{debut, fin};
            return nb + 1;
        }
        return nb;
    }

    // Angle de la sinusoïde pour un échantillon donné
    private static double angleDe(int indexRelatif, double frequence) {
        double t = indexRelatif / (double) StdAudio.SAMPLE_RATE;
        return 2.0 * Math.PI * frequence * t;
    }

    // Longueur du vecteur (a, b)
    private static double norme(double a, double b) {
        return Math.sqrt(a * a + b * b);
    }

    // Score de présence d'une fréquence (fonction du sujet)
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

    // Balaie les fréquences et retourne celle qui a le meilleur score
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

    // Balayage rapide sur toute la plage
    private static double balayageGrossier(double[] signal,
                                           int debut, int fin) {
        return meilleureFrequence(signal, debut, fin, FMIN, FMAX,
                PAS_BALAYAGE_GROSSIER, FMIN);
    }

    // Balayage précis autour d'un candidat
    private static double balayageFin(double[] signal, int debut, int fin,
                                      double centre) {
        double marge = PAS_BALAYAGE_GROSSIER;
        return meilleureFrequence(signal, debut, fin,
                centre - marge, centre + marge,
                PAS_BALAYAGE_FIN, centre);
    }

    // Fréquence dominante (en Hz) entre debut et fin
    public static double frequenceDominante(double[] signal,
                                            int debut, int fin) {
        double approximation = balayageGrossier(signal, debut, fin);
        return balayageFin(signal, debut, fin, approximation);
    }

    // Position dans l'alphabet pour une fréquence
    private static int indexDansAlphabet(double frequence) {
        return (int) Math.round((frequence - FMIN) / FREQUENCY_STEP);
    }

    // Vrai si le symbole peut être prononcé
    private static boolean estIndexPrononce(int i) {
        int nbPrononces = ALPHABET.length() - NB_SYMBOLES_NON_PRONONCES;
        return i >= 0 && i < nbPrononces;
    }

    // Caractère associé à une fréquence
    public static char caractere(double frequence) {
        int i = indexDansAlphabet(frequence);
        if (!estIndexPrononce(i)) {
            return '?';
        }
        return ALPHABET.charAt(i);
    }

    // Vrai si le reste ressemble plus à une ponctuation qu'à un espace
    private static boolean ressembleAPonctuation(double resteMs) {
        return resteMs > SEUIL_PONCTUATION_MS;
    }

    // Vrai s'il reste assez de silence pour un symbole
    private static boolean resteUnSymbole(double resteMs) {
        return resteMs > SEUIL_ESPACE_MS;
    }

    // Traduit un silence (en ms) en espaces ou ponctuation
    public static String silenceEnTexte(double dureeMs) {
        double reste = dureeMs - PAUSE_ENTRE_LETTRES_MS;
        StringBuilder texte = new StringBuilder();

        while (resteUnSymbole(reste)) {
            if (ressembleAPonctuation(reste)) {
                // On ne sait pas laquelle : on met un point
                texte.append(".");
                reste -= PONCTUATION_COMPLETE_MS;
            } else {
                texte.append(" ");
                reste -= ESPACE_COMPLET_MS;
            }
        }
        return texte.toString();
    }

    // Durée d'une partie en millisecondes
    private static double dureeEnMs(int debut, int fin) {
        return (fin - debut) * 1000.0 / StdAudio.SAMPLE_RATE;
    }

    // Les sons sont aux indices pairs
    private static boolean estUnSon(int indexPartie) {
        return indexPartie % 2 == 0;
    }

    // Vrai pour la dernière partie du signal
    private static boolean estDernierePartie(int indexPartie,
                                             double[][] parties) {
        return indexPartie == parties.length - 1;
    }

    // Un son devient une lettre
    private static char decoderSon(double[] signal, int debut, int fin) {
        return caractere(frequenceDominante(signal, debut, fin));
    }

    // Un silence devient des espaces ou de la ponctuation
    private static String decoderSilence(int debut, int fin) {
        return silenceEnTexte(dureeEnMs(debut, fin));
    }

    // Décode tout le signal en texte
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