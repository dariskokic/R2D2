import java.awt.*;

/*
 * C'est une classe créée à partir de zéro
 * et utilisée dans des TP précédents.
 * Même si la classe n'utilise pas toutes ses méthodes, elle m'a permis
 * d'en apprendre grandement plus sur la programmation orienté objet.
 * Elle prend comme valeur une position en X et Y
 * qui est ici la position horizontale et verticale.
 */

public class Position {
    /**
     * Champ qui permet de storer des variables X et Y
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
     * Renvoie les instances de l'objet en String sans avoir à convertir
     * @return les valeurs X et Y en un string
     */
    @Override
    public String toString(){
        return "x : " + x + " y : " + y;
    }

    /**
     * Renvoie le coefficient directeur entre deux points en un double
     * @param other la cible à la quelle on compare
     * @return le coefficient directeur
     */
    double slopeTo(Position other){
        return (other.y - y) / (other.x - x);
    }

    /**
     * Renvoie le coefficient directeur entre
     * deux points avec deux doubles X et Y
     * @param other la cible à la quelle on compare
     * @return le coefficient directeur X et Y
     */
    Position slopeSeparate(Position other){
        return new Position(other.x - x, other.y - y);
    }

    /**
     * Renvoie la distance entre deux points
     * @param other la cible à la quelle on compare
     * @return la distance
     */
    double distanceTo(Position other){
        Position slope = slopeSeparate(other);
        return Math.sqrt((slope.x * slope.x) + (slope.y * slope.y));
    }

    /**
     * Normalise un vecteur tel que son angle est de 45°,
     * la vitesse sera la même qu'un angle de 90° ou 0°
     * @param other la cible à la quelle on compare
     * @param length la taille du vecteur à normaliser
     * @return le coefficient normalisé
     */
    Position normalizeVector(Position other, double length){
        double coeffX = slopeSeparate(other).x;
        double coeffY = slopeSeparate(other).y;
        double distance = distanceTo(other);

        return new Position(coeffX / distance * length,
                coeffY / distance * length);
    }

    /**
     * Permet de bouger les points X et Y par des valeurs choisies
     * @param moveX la distance de déplacement voulu en X
     * @param moveY la distance de déplacement voulu en Y
     */
    void move(double moveX, double moveY){
        x += moveX;
        y += moveY;
    }

    /**
     * Permet de dessiner un trait animé allant
     * d'un point à un autre à une vitesse choisie
     * @param other la cible à la quelle on compare
     * @param speed la taille du pas entre chaque point
     */
    void drawMoveTo(Position other, double speed){
        while (distanceTo(other) > speed){
            double initX = x;
            double initY = y;

            move(normalizeVector(other, speed).x, normalizeVector(other, speed).y);
            System.out.println(x + "" + y);

            StdDraw.line(initX, initY, x, y);
        }
        x = other.x;
        y = other.y;
        System.out.println(x + " " + y);
    }

    /**
     * Permet de faire un seul pas d'une taille
     * choisie se dirigeant vers une cible
     * @param other la cible à la quelle on compare
     * @param stepSize la taille d'un pas
     */
    void drawMoveStep(Position other, double stepSize){
        double initX = x;
        double initY = y;

        move(normalizeVector(other, stepSize).x, normalizeVector(other, stepSize).y);
        System.out.println(x + "" + y);

        StdDraw.line(initX, initY, x, y);
        System.out.println(x + " " + y);
    }

    /**
     * Dessine un carré d'une couleur, taille et remplissage choisie
     * @param color la couleur choisie pour la carré
     * @param size la taille choisie pour la carré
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

    /**
     * Dessine un texte caractère par caractère
     * d'une couleur et d'un texte choisi
     * @param color la couleur choisie pour le texte
     * @param input le texte que l'on veut écrire
     */
    void drawAnimatedText(Color color, String input){
        StdDraw.setPenColor(color);
        for (int i = 0; i < input.length(); i++)
            drawText(color, input.substring(0, i + 1));
    }
}
