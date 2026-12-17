import java.io.File;
import java.util.Scanner;

public class R2D2speechToText {

    // Plage de fréquences donnée par le sujet
    public static final double FMIN = 150.0;
    public static final double FMAX = 3000.0;

    // Mêmes symboles et même pas que dans R2D2TextToSpeech :
    // sinon le décodage est faux
    public static final String ALPHABET =
            "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'"
                    + "iîïjklmnoôöpqrstuùvwxyz0123456789.;?";
    public static final double FREQUENCY_STEP =
            (FMAX - FMIN) / ALPHABET.length();

    // Durées utilisées à la génération du son (en ms)
    public static final int PAUSE_ENTRE_LETTRES_MS = 5;
    public static final int DUREE_ESPACE_MS = 50;
    public static final int DUREE_PONCTUATION_MS = 150;

    // Réglages pour repérer les silences
    // (le signal est généré, donc les silences valent 0)
    public static final double EPS = 1e-4;
    // un vrai silence = au moins 100 échantillons nuls d'affilée
    public static final int SILENCE_MIN = 100;

    /**
     * Décode un fichier audio et affiche le texte. Le fichier peut être
     * donné en argument, sinon un menu le demande à l'utilisateur.
     *
     * @param args fichier audio à décoder (facultatif)
     */
    public static void main(String[] args) {
        String fichier;
        if (args.length > 0 && estFichierValide(args[0])) {
            fichier = args[0];
        } else {
            fichier = demanderFichier();
        }
        if (fichier == null) {
            return;
        }
        double[] signal = StdAudio.read(fichier);
        double[][] parties = decouper(signal);
        System.out.println(decoder(signal, parties));
    }

    /**
     * Indique si un nom correspond à un fichier audio existant.
     *
     * @param nom nom du fichier
     * @return vrai si le fichier existe et se termine par ".wav"
     */
    private static boolean estFichierValide(String nom) {
        return nom.endsWith(".wav") && new File(nom).isFile();
    }

    /**
     * Affiche le menu et redemande tant que le nom du fichier n'est pas
     * valide.
     *
     * @return le nom du fichier choisi, ou null si l'utilisateur quitte
     */
    public static String demanderFichier() {
        Scanner clavier = new Scanner(System.in);
        String fichier = null;
        boolean continuer = true;

        while (continuer) {
            System.out.println("1 - Entrer le nom du fichier (.wav)\n2 - Quitter");
            String choix = clavier.nextLine();

            switch (choix) {
                case "1":
                    System.out.println("Nom du fichier :");
                    String nom = clavier.nextLine();
                    if (estFichierValide(nom)) {
                        fichier = nom;
                        continuer = false;
                    } else {
                        System.out.println("Fichier introuvable.");
                    }
                    break;
                case "2":
                    continuer = false;
                    break;
                default:
                    System.out.println("Choix invalide.");
            }
        }
        return fichier;
    }

    /**
     * Cherche la fin du son qui commence à une position donnée.
     * On s'arrête après SILENCE_MIN zéros d'affilée (une sinusoïde passe
     * par 0 de temps en temps).
     *
     * @param signal échantillons du fichier audio
     * @param debut  indice de début du son
     * @return l'indice qui suit le dernier échantillon non nul du son
     */
    public static int trouverFinDuSon(double[] signal, int debut) {
        int fin = debut;
        int zeros = 0;
        int i = debut;

        while (i < signal.length && zeros < SILENCE_MIN) {
            if (Math.abs(signal[i]) > EPS) {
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
    public static int trouverFinDuSilence(double[] signal, int debut) {
        int j = debut;
        while (j < signal.length && Math.abs(signal[j]) <= EPS) {
            j++;
        }
        return j;
    }

    /**
     * Découpe le signal en parties successives : son, silence, son...
     *
     * @param signal échantillons du fichier audio
     * @return un tableau de parties {debut, fin} (fin exclue)
     */
    public static double[][] decouper(double[] signal) {
        int n = signal.length;
        double[][] parties = new double[2 * (n / SILENCE_MIN + 1)][];
        int nb = 0;
        int i = 0;

        while (i < n) {
            int finSon = trouverFinDuSon(signal, i);
            if (finSon > i) {
                parties[nb] = new double[]{i, finSon};
                nb++;
            }

            int finSilence = trouverFinDuSilence(signal, finSon);
            if (finSilence > finSon) {
                parties[nb] = new double[]{finSon, finSilence};
                nb++;
            }
            i = finSilence;
        }

        // Recopie à la taille exacte
        double[][] resultat = new double[nb][];
        System.arraycopy(parties, 0, resultat, 0, nb);
        return resultat;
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
    public static double scoreFrequence(double[] echantillons,
                                        int debut, int fin,
                                        double frequence) {
        double sommeCos = 0.0;
        double sommeSin = 0.0;

        for (int i = debut; i < fin; i++) {
            double t = (i - debut) / (double) StdAudio.SAMPLE_RATE;
            double angle = 2.0 * Math.PI * frequence * t;
            sommeCos += echantillons[i] * Math.cos(angle);
            sommeSin += echantillons[i] * Math.sin(angle);
        }
        double norme = Math.sqrt(sommeCos * sommeCos + sommeSin * sommeSin);
        return norme / (fin - debut);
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
        // Étape 1 : balayage rapide tous les 10 Hz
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

    /**
     * Donne le caractère associé à une fréquence.
     *
     * @param frequence fréquence (en Hz)
     * @return le caractère correspondant, ou '?' si la fréquence est
     *         invalide
     */
    public static char caractere(double frequence) {
        int i = (int) Math.round((frequence - FMIN) / FREQUENCY_STEP);
        // Les 3 derniers symboles (ponctuation) ne sont jamais prononcés
        if (i < 0 || i >= ALPHABET.length() - 3) {
            return '?';
        }
        return ALPHABET.charAt(i);
    }

    /**
     * Traduit un silence en espaces ou en ponctuation.
     * Le silence contient d'abord la pause de 5 ms après la lettre, puis
     * 55 ms par espace (50 + pause) ou 155 ms par ponctuation (150 + pause).
     *
     * @param dureeMs durée du silence (en ms)
     * @return les espaces et points correspondants
     */
    public static String silenceEnTexte(double dureeMs) {
        double reste = dureeMs - PAUSE_ENTRE_LETTRES_MS;
        StringBuilder texte = new StringBuilder();

        while (reste > (DUREE_ESPACE_MS + PAUSE_ENTRE_LETTRES_MS) / 2.0) {
            if (reste > 105) {
                // Plus proche de 155 que de 55 : ponctuation (on met un point)
                texte.append(".");
                reste -= DUREE_PONCTUATION_MS + PAUSE_ENTRE_LETTRES_MS;
            } else {
                texte.append(" ");
                reste -= DUREE_ESPACE_MS + PAUSE_ENTRE_LETTRES_MS;
            }
        }
        return texte.toString();
    }

    /**
     * Décode tout le signal : chaque son devient une lettre, chaque silence
     * un espace ou une ponctuation.
     *
     * @param signal  échantillons du fichier audio
     * @param parties parties du signal, obtenues avec decouper
     * @return le texte décodé
     */
    public static String decoder(double[] signal, double[][] parties) {
        StringBuilder resultat = new StringBuilder();

        for (int p = 0; p < parties.length; p++) {
            int debut = (int) parties[p][0];
            int fin = (int) parties[p][1];

            if (p % 2 == 0) {
                // Les sons sont aux indices pairs
                double frequence = frequenceDominante(signal, debut, fin);
                resultat.append(caractere(frequence));
            } else if (p < parties.length - 1) {
                // Le dernier silence (fin de fichier) est ignoré
                double dureeMs = (fin - debut) * 1000.0 / StdAudio.SAMPLE_RATE;
                resultat.append(silenceEnTexte(dureeMs));
            }
        }
        return resultat.toString();
    }
}