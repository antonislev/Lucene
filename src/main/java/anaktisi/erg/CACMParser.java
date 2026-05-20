package anaktisi.erg;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// Μια απλή κλάση για να κρατάμε τα δεδομένα κάθε εγγράφου
class MyDocument {
    private String id;
    private String title = "";
    private String author = "";
    private String abstractText = "";

    // Getters and Setters
    public void setId(String id) { this.id = id; }
    public String getId() { return id; }
    
    public void setTitle(String title) { this.title = title; }
    public String getTitle() { return title; }
    
    public void setAuthor(String author) { this.author = author; }
    public String getAuthor() { return author; }
    
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }
    public String getAbstractText() { return abstractText; }
}

public class CACMParser {

    public List<MyDocument> parse(String filePath) throws IOException {
        List<MyDocument> docs = new ArrayList<>();
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        
        String line;
        MyDocument currentDoc = null;
        String currentTag = ""; // Κρατάμε ποιο πεδίο διαβάζουμε (.T, .W, .A)
        
        while ((line = reader.readLine()) != null) {
            if (line.startsWith(".I")) {
                // Αν βρούμε νέο ID, αποθηκεύουμε το προηγούμενο έγγραφο
                if (currentDoc != null) {
                    docs.add(currentDoc);
                }
                // Δημιουργία νέου εγγράφου
                currentDoc = new MyDocument();
                // Το ID είναι το νούμερο μετά το .I (π.χ. ".I 1")
                currentDoc.setId(line.substring(3).trim());
                currentTag = ""; 
            } else if (line.startsWith(".T")) {
                currentTag = "T"; // Ξεκινάει ο Τίτλος
            } else if (line.startsWith(".W")) {
                currentTag = "W"; // Ξεκινάει η Σύνοψη (Abstract)
            } else if (line.startsWith(".A")) {
                currentTag = "A"; // Ξεκινάει ο Συγγραφέας
            } else if (line.startsWith(".")) {
                currentTag = ""; // Άλλα tags (.B, .N, .X) που αγνοούμε 
            } else {
                // Εδώ διαβάζουμε το περιεχόμενο των πεδίων
                if (currentDoc != null) {
                    switch (currentTag) {
                        case "T":
                            currentDoc.setTitle(currentDoc.getTitle() + " " + line);
                            break;
                        case "W":
                            currentDoc.setAbstractText(currentDoc.getAbstractText() + " " + line);
                            break;
                        case "A":
                            currentDoc.setAuthor(currentDoc.getAuthor() + " " + line);
                            break;
                    }
                }
            }
        }
        // Προσθήκη του τελευταίου εγγράφου
        if (currentDoc != null) {
            docs.add(currentDoc);
        }
        
        reader.close();
        return docs;
    }
}