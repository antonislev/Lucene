package anaktisi.erg;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.similarities.ClassicSimilarity;
import org.apache.lucene.store.FSDirectory;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.*;

public class EvaluationRunner {

    // Μέθοδος για φόρτωση των σωστών απαντήσεων (Ground Truth)
    private static Map<Integer, Set<String>> loadQrels(String filePath) throws Exception {
        Map<Integer, Set<String>> qrels = new HashMap<>();
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length < 2) continue;
            
            int queryId = Integer.parseInt(parts[0]);
            String docId = parts[1]; // Το ID του σχετικού εγγράφου
            
            qrels.putIfAbsent(queryId, new HashSet<>());
            qrels.get(queryId).add(docId);
        }
        reader.close();
        return qrels;
    }

    // Μέθοδος για φόρτωση των ερωτήσεων (Queries)
    private static Map<Integer, String> loadQueries(String filePath) throws Exception {
        Map<Integer, String> queries = new TreeMap<>();
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        String line;
        int currentId = 0;
        StringBuilder currentText = new StringBuilder();

        while ((line = reader.readLine()) != null) {
            if (line.startsWith(".I")) {
                if (currentId != 0) queries.put(currentId, currentText.toString().trim());
                currentId = Integer.parseInt(line.substring(3).trim());
                currentText = new StringBuilder();
            } else if (line.startsWith(".W")) {
                // skip tag
            } else if (!line.startsWith(".")) {
                currentText.append(line).append(" ");
            }
        }
        if (currentId != 0) queries.put(currentId, currentText.toString().trim());
        reader.close();
        return queries;
    }

    public static void main(String[] args) {
        try {
            String indexPath = "index";
            String queryFile = "query.text"; // Βεβαιωθείτε ότι υπάρχει στον φάκελο
            String qrelsFile = "qrels.text"; // Βεβαιωθείτε ότι υπάρχει στον φάκελο
            
            // 1. Άνοιγμα Index & Ρύθμιση Μοντέλου
            IndexSearcher searcher = new IndexSearcher(DirectoryReader.open(FSDirectory.open(Paths.get(indexPath))));
            
            searcher.setSimilarity(new BM25Similarity());
             

            Analyzer analyzer = new MyCustomAnalyzer();
            QueryParser parser = new QueryParser("contents", analyzer);

            // 2. Φόρτωση Δεδομένων
            Map<Integer, String> queries = loadQueries(queryFile);
            Map<Integer, Set<String>> qrels = loadQrels(qrelsFile);
            
            // Αρχείο εξόδου για Excel
            PrintWriter writer = new PrintWriter("results_bm25.csv"); // Αλλάξτε όνομα σε results_vector.csv ανάλογα
            writer.println("QueryID,Recall,Precision");

            System.out.println("Running evaluation for " + queries.size() + " queries...");

            // 3. Εκτέλεση για κάθε ερώτηση
            for (Map.Entry<Integer, String> entry : queries.entrySet()) {
                int qId = entry.getKey();
                String qText = entry.getValue();

                // Αν δεν υπάρχουν qrels για αυτή την ερώτηση, την αγνοούμε
                if (!qrels.containsKey(qId)) continue;
                Set<String> relevantDocs = qrels.get(qId);

                try {
                    // Καθαρισμός ερωτήματος από ειδικούς χαρακτήρες
                    qText = qText.replaceAll("[^a-zA-Z0-9\\s]", ""); 
                    Query query = parser.parse(qText);
                    
                    // Παίρνουμε τα top 50 αποτελέσματα
                    TopDocs results = searcher.search(query, 50);
                    
                    int relevantFound = 0;
                    int retrieved = 0;

                    // Υπολογισμός Precision/Recall βήμα-βήμα
                    for (ScoreDoc sd : results.scoreDocs) {
                        retrieved++;
                        String docId = searcher.storedFields().document(sd.doc).get("id");

                        if (relevantDocs.contains(docId)) {
                            relevantFound++;
                        }

                        double recall = (double) relevantFound / relevantDocs.size();
                        double precision = (double) relevantFound / retrieved;

                        // Εγγραφή στο CSV: ID Ερώτησης, Ανάκληση, Ακρίβεια
                        writer.printf("%d,%.4f,%.4f%n", qId, recall, precision);
                    }
                } catch (Exception e) {
                    System.err.println("Skipping query " + qId + ": " + e.getMessage());
                }
            }
            writer.close();
            System.out.println("Evaluation Done! Check output CSV.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}