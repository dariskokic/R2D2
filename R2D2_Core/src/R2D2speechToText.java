/*
    Auteurs : Daris KOKIC & Noah Faouz
    Groupe : 12 - A2
 */

public class R2D2speechToText {

    // Plage de fréquences donnée par le sujet
    public static final double FMIN = 150.0;
    public static final double FMAX = 3000.0;

    // Mêmes symboles et même pas que dans R2D2TextToSpeech : sinon le décodage est faux
    public static final String ALPHABET = "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'" +
            "iîïjklmnoôöpqrstuùvwxyz0123456789.;?";
    public static final double FREQUENCY_STEP = (FMAX - FMIN) / ALPHABET.length();

    // Durées utilisées à la génération du son (en ms)
    public static final int PAUSE_ENTRE_LETTRES_MS = 5;
    public static final int DUREE_ESPACE_MS = 50;
    public static final int DUREE_PONCTUATION_MS = 150;

    // Réglages pour repérer les silences (le signal est généré, donc les silences valent 0)
    public static final double EPS = 1e-4;
    public static final int SILENCE_MIN = 100; // un vrai silence = au moins 100 échantillons nuls d'affilée

    public static void main(String[] args) {
        // Le fichier peut être donné en argument, sinon on prend l'exemple
        String fichier = args.length > 0 ? args[0] : "exemple.wav";
        double[] signal = StdAudio.read(fichier);

        double[][] parties = decouper(signal);
        String resultat = decoder(signal, parties);

        System.out.println(resultat);
    }

    /**
     * Découpe le signal en parties successives : son, silence, son, silence...
     * Chaque partie est une ligne {debut, fin} en échantillons (fin exclue).
     */
    public static double[][] decouper(double[] signal) {
        int n = signal.length;
        // Tableau volontairement trop grand, recopié à la bonne taille à la fin
        double[][] parties = new double[2 * (n / SILENCE_MIN + 1)][];
        int nb = 0;
        int i = 0;

        while (i < n) {
            // 1) Le son : on avance tant qu'on n'a pas rencontré un vrai silence.
            // Une sinusoïde passe par 0 de temps en temps, d'où le compteur de zéros consécutifs.
            int debut = i;
            int fin = i;        // fin du dernier échantillon non nul
            int zeros = 0;
            while (i < n && zeros < SILENCE_MIN) {
                if (Math.abs(signal[i]) > EPS) {
                    fin = i + 1;
                    zeros = 0;
                } else {
                    zeros++;
                }
                i++;
            }
            if (fin > debut) {
                parties[nb] = new double[]{debut, fin};
                nb++;
            }

            // 2) Le silence qui suit : jusqu'au prochain échantillon non nul
            int j = fin;
            while (j < n && Math.abs(signal[j]) <= EPS) {
                j++;
            }
            if (j > fin) {
                parties[nb] = new double[]{fin, j};
                nb++;
            }
            i = j;
        }

        // Recopie à la taille exacte
        double[][] resultat = new double[nb][];
        for (int k = 0; k < nb; k++) {
            resultat[k] = parties[k];
        }
        return resultat;
    }

    /** Score de présence de la fréquence dans [debut ; fin[ (fonction fournie par le sujet) */
    private static double scoreFrequence(double[] echantillons, int debut, int fin, double frequence) {
        double sommeCos = 0.0;
        double sommeSin = 0.0;

        for (int i = debut; i < fin; i++) {
            double t = (i - debut) / (double) StdAudio.SAMPLE_RATE;
            double angle = 2.0 * Math.PI * frequence * t;
            sommeCos += echantillons[i] * Math.cos(angle);
            sommeSin += echantillons[i] * Math.sin(angle);
        }

        return Math.sqrt(sommeCos * sommeCos + sommeSin * sommeSin) / (fin - debut);
    }

    /** Fréquence dominante (en Hz) dans [debut ; fin[, cherchée entre FMIN et FMAX */
    public static double frequenceDominante(double[] signal, int debut, int fin) {
        // Étape 1 : balayage rapide tous les 10 Hz pour trouver la zone
        double meilleure = FMIN;
        double scoreMax = -1;
        for (double f = FMIN; f <= FMAX; f += 10.0) {
            double score = scoreFrequence(signal, debut, fin, f);
            if (score > scoreMax) {
                scoreMax = score;
                meilleure = f;
            }
        }
        // Étape 2 : balayage précis (0,5 Hz) autour du meilleur candidat
        double centre = meilleure;
        for (double f = centre - 10.0; f <= centre + 10.0; f += 0.5) {
            double score = scoreFrequence(signal, debut, fin, f);
            if (score > scoreMax) {
                scoreMax = score;
                meilleure = f;
            }
        }
        return meilleure;
    }

    /** Caractère associé à une fréquence (on retrouve sa position dans l'alphabet) */
    public static char caractere(double frequence) {
        int i = (int) Math.round((frequence - FMIN) / FREQUENCY_STEP);
        // Les 3 derniers symboles (ponctuation) ne sont jamais prononcés
        if (i < 0 || i >= ALPHABET.length() - 3) {
            return '?';
        }
        return ALPHABET.charAt(i);
    }

    /**
     * Traduit un silence (en ms) en espaces ou ponctuation.
     * Le silence contient d'abord la pause de 5 ms après la lettre, puis
     * 55 ms par espace (50 + pause) ou 155 ms par ponctuation (150 + pause).
     */
    public static String silenceEnTexte(double dureeMs) {
        double reste = dureeMs - PAUSE_ENTRE_LETTRES_MS;
        String texte = "";
        while (reste > (DUREE_ESPACE_MS + PAUSE_ENTRE_LETTRES_MS) / 2.0) {
            if (reste > 105) {
                // Plus proche de 155 que de 55 : ponctuation (on ne sait pas laquelle, on met un point)
                texte += ".";
                reste -= DUREE_PONCTUATION_MS + PAUSE_ENTRE_LETTRES_MS;
            } else {
                texte += " ";
                reste -= DUREE_ESPACE_MS + PAUSE_ENTRE_LETTRES_MS;
            }
        }
        return texte;
    }

    /** Décode tout le signal : chaque son devient une lettre, chaque silence un espace ou une ponctuation */
    public static String decoder(double[] signal, double[][] parties) {
        String resultat = "";
        for (int p = 0; p < parties.length; p++) {
            int debut = (int) parties[p][0];
            int fin = (int) parties[p][1];
            if (p % 2 == 0) {
                // Les sons sont aux indices pairs (le fichier commence par un son)
                resultat += caractere(frequenceDominante(signal, debut, fin));
            } else if (p < parties.length - 1) {
                // Le tout dernier silence marque la fin du fichier : on l'ignore
                resultat += silenceEnTexte((fin - debut) * 1000.0 / StdAudio.SAMPLE_RATE);
            }
        }
        return resultat;
    }
}