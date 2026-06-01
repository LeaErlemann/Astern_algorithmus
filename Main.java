import java.util.*;

/**
 * Vergleich von Dijkstra, Greedy Best-First Search und A*
 * Beispielgraph: vereinfachte Routenplanung Bocholt -> Düsseldorf
 *
 * Alle Kantenkosten und Heuristikwerte sind selbst gewählte
 * Demonstrationswerte und entsprechen keinen echten Kartendaten.
 */
public class Main {

    // =====================================================================
    //  Graphdaten
    // =====================================================================

    /** Adjazenzliste: Ort -> (Nachbarort -> Kosten) */
    static final Map<String, Map<String, Integer>> GRAPH = new HashMap<>();

    /**
     * Heuristik h(n): geschätzte Restkosten bis Düsseldorf.
     * Die Werte sind zulässig (h(n) <= tatsächliche Restkosten)
     * und wurden für dieses Demonstrationsbeispiel selbst gewählt.
     */
    static final Map<String, Integer> H = new HashMap<>();

    // =====================================================================
    //  Suchmodus: legt die Bewertungsfunktion f(n) fest
    // =====================================================================
    enum Modus {
        DIJKSTRA,  // f(n) = g(n)           – nur bisherige Kosten
        GREEDY,    // f(n) = h(n)           – nur Heuristik
        ASTAR      // f(n) = g(n) + h(n)   – beides kombiniert
    }

    // =====================================================================
    //  Suchzustand für die PriorityQueue
    // =====================================================================
    static class Zustand {
        String ort;          // Name des aktuellen Knotens
        int    gKosten;      // bisherige Pfadkosten g(n) vom Startknoten
        int    fWert;        // Priorität in der offenen Liste: f(n)
        String vorgaenger;   // für die spätere Pfadrekonstruktion

        Zustand(String ort, int gKosten, int fWert, String vorgaenger) {
            this.ort        = ort;
            this.gKosten    = gKosten;
            this.fWert      = fWert;
            this.vorgaenger = vorgaenger;
        }
    }

    // =====================================================================
    //  Hauptprogramm
    // =====================================================================
    public static void main(String[] args) {
        graphAufbauen();
        heuristikInitialisieren();

        System.out.println("============================================================");
        System.out.println("  Suchalgorithmen-Vergleich: Bocholt -> Duesseldorf");
        System.out.println("============================================================");
        System.out.println();

        suche("Bocholt", "Düsseldorf", Modus.DIJKSTRA);
        suche("Bocholt", "Düsseldorf", Modus.GREEDY);
        suche("Bocholt", "Düsseldorf", Modus.ASTAR);
    }

    // =====================================================================
    //  Graphaufbau: Knoten und Kanten
    // =====================================================================
    static void graphAufbauen() {
        // Hauptroute: Bocholt - Hamminkeln - Wesel - Duisburg - Düsseldorf
        kante("Bocholt",    "Hamminkeln",  18);
        kante("Hamminkeln", "Wesel",       16);
        kante("Wesel",      "Duisburg",    36);
        kante("Duisburg",   "Düsseldorf",  29);

        // Südliche Route über Borken, Dorsten, Bottrop, Essen
        kante("Bocholt",  "Rhede",         8);
        kante("Rhede",    "Borken",        14);
        kante("Borken",   "Dorsten",       32);
        kante("Dorsten",  "Bottrop",       25);
        kante("Bottrop",  "Essen",         15);
        kante("Essen",    "Düsseldorf",    35);

        // Nördliche Verbindung (Sackgasse): Isselburg - Rees - Emmerich - Kleve
        kante("Bocholt",   "Isselburg",   17);
        kante("Isselburg", "Rees",        15);
        kante("Rees",      "Emmerich",    18);
        kante("Emmerich",  "Kleve",       13);

        // Querverbindungen über Oberhausen
        kante("Wesel",      "Oberhausen",  42);
        kante("Oberhausen", "Duisburg",    12);
        kante("Oberhausen", "Düsseldorf",  37);

        // Verbindung über Neuss
        kante("Wesel",  "Neuss",           80);
        kante("Neuss",  "Düsseldorf",      12);
    }

    /** Fügt eine ungerichtete Kante in den Graphen ein. */
    static void kante(String von, String nach, int kosten) {
        GRAPH.computeIfAbsent(von,  k -> new HashMap<>()).put(nach, kosten);
        GRAPH.computeIfAbsent(nach, k -> new HashMap<>()).put(von,  kosten);
    }

    static void heuristikInitialisieren() {
        // Selbst gewählte Demonstrationswerte – keine echten Kartendaten
        H.put("Bocholt",     88);
        H.put("Hamminkeln",  70);
        H.put("Wesel",       55);
        H.put("Duisburg",    25);
        H.put("Düsseldorf",   0);
        H.put("Rhede",       95);
        H.put("Borken",      88);
        H.put("Dorsten",     62);
        H.put("Bottrop",     42);
        H.put("Essen",       34);
        H.put("Isselburg",  105);
        H.put("Rees",       120);
        H.put("Emmerich",   135);
        H.put("Kleve",      145);
        H.put("Oberhausen",  32);
        H.put("Neuss",        8);
    }

    // =====================================================================
    //  Allgemeine Suchfunktion (Dijkstra / Greedy Best-First / A*)
    // =====================================================================
    static void suche(String start, String ziel, Modus modus) {

        // Algorithmusname und Bewertungsfunktion für die Ausgabe bestimmen
        String name, funktion;
        switch (modus) {
            case DIJKSTRA: name = "Dijkstra-Algorithmus";      funktion = "f(n) = g(n)";        break;
            case GREEDY:   name = "Greedy Best-First Search";   funktion = "f(n) = h(n)";        break;
            default:       name = "A*-Algorithmus";             funktion = "f(n) = g(n) + h(n)"; break;
        }

        // --- Datenstrukturen ---

        // Offene Liste: Knoten nach f-Wert sortiert (kleinster f-Wert zuerst)
        PriorityQueue<Zustand> offeneListe =
                new PriorityQueue<>(Comparator.comparingInt(z -> z.fWert));

        // Beste bekannte g-Kosten für jeden Knoten (Unbekannte = Integer.MAX_VALUE)
        Map<String, Integer> besteG = new HashMap<>();

        // Geschlossene Menge: bereits vollständig expandierte Knoten
        Set<String> geschlossen = new HashSet<>();

        // Vorgänger eines Knotens (wird beim Expandieren gesetzt, für Pfadrekonstruktion)
        Map<String, String> vorgaenger = new HashMap<>();

        // Reihenfolge, in der Knoten expandiert wurden (für die Ausgabe)
        List<String> expansion = new ArrayList<>();

        // --- Startknoten initialisieren ---
        int startF = fWert(0, H.get(start), modus);
        offeneListe.add(new Zustand(start, 0, startF, null));
        besteG.put(start, 0);

        boolean gefunden = false;

        // --- Hauptschleife ---
        while (!offeneListe.isEmpty()) {

            // Knoten mit kleinstem f-Wert aus der offenen Liste entnehmen (= expandieren)
            Zustand aktuell = offeneListe.poll();

            // Veralteten Eintrag überspringen: Knoten wurde bereits über einen
            // günstigeren Pfad expandiert und ist schon in der geschlossenen Menge.
            if (geschlossen.contains(aktuell.ort)) {
                continue;
            }

            // Knoten als expandiert markieren
            geschlossen.add(aktuell.ort);
            expansion.add(aktuell.ort);
            vorgaenger.put(aktuell.ort, aktuell.vorgaenger);

            // Zielknoten erreicht? -> Suche beenden
            if (aktuell.ort.equals(ziel)) {
                gefunden = true;
                break;
            }

            // Nachbarknoten untersuchen
            Map<String, Integer> nachbarn =
                    GRAPH.getOrDefault(aktuell.ort, Collections.emptyMap());

            for (Map.Entry<String, Integer> eintrag : nachbarn.entrySet()) {
                String nachbar      = eintrag.getKey();
                int    kantenkosten = eintrag.getValue();

                // Bereits expandierte Knoten nicht erneut betrachten
                if (geschlossen.contains(nachbar)) {
                    continue;
                }

                int neueG = aktuell.gKosten + kantenkosten;

                // Nur in die offene Liste aufnehmen, wenn dieser Pfad günstiger ist
                // als der bisher beste bekannte Pfad zu diesem Knoten.
                if (neueG < besteG.getOrDefault(nachbar, Integer.MAX_VALUE)) {
                    besteG.put(nachbar, neueG);
                    int f = fWert(neueG, H.get(nachbar), modus);
                    offeneListe.add(new Zustand(nachbar, neueG, f, aktuell.ort));
                }
            }
        }

        // --- Ergebnisausgabe ---
        System.out.println("--- " + name + " ---");
        System.out.println("Bewertungsfunktion   : " + funktion);

        if (gefunden) {
            // Pfad durch Rückverfolgung der Vorgänger rekonstruieren
            List<String> pfad = new ArrayList<>();
            String schritt = ziel;
            while (schritt != null) {
                pfad.add(0, schritt);
                schritt = vorgaenger.get(schritt);
            }
            System.out.println("Route                : " + String.join(" -> ", pfad));
            System.out.println("Gesamtkosten         : " + besteG.get(ziel) + " km");
        } else {
            System.out.println("Kein Pfad gefunden.");
        }

        System.out.println("Expandierte Knoten   : " + expansion.size());
        System.out.println("Expansionsreihenfolge: " + String.join(", ", expansion));
        System.out.println();
    }

    // =====================================================================
    //  Hilfsfunktion: f-Wert je nach Suchmodus berechnen
    // =====================================================================
    static int fWert(int g, int h, Modus modus) {
        switch (modus) {
            case DIJKSTRA: return g;
            case GREEDY:   return h;
            default:       return g + h; // A*
        }
    }
}
