package anaktisi.erg;
import java.nio.file.Paths;
import java.util.List;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.FieldType;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexOptions;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
// Imports για τα Μοντέλα Σύγκρισης (Part 2)
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.similarities.ClassicSimilarity;

public class Indexer {

    public void createIndex(String indexDir, List<MyDocument> docs) throws Exception {
        // 1. Ορισμός φακέλου αποθήκευσης του ευρετηρίου
        Directory dir = FSDirectory.open(Paths.get(indexDir));
        
        // 2. Ρύθμιση του Analyzer (Stopwords + Porter Stemmer) 
        Analyzer analyzer = new MyCustomAnalyzer();
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        
        // 3. Ρύθμιση Mode (Δημιουργία νέου index κάθε φορά)
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE);

        // -------------------------------------------------------------------------
        // PART 2: ΕΠΙΛΟΓΗ ΜΟΝΤΕΛΟΥ (SIMILARITY) 
        // -------------------------------------------------------------------------
        // Για το 1ο Μέρος ή για το Πείραμα Α (Vector Space):
        //config.setSimilarity(new ClassicSimilarity());

        // Για το 2ο Μέρος (Πείραμα Β - BM25):
        // Η Lucene από default χρησιμοποιεί BM25, αλλά το δηλώνουμε ρητά για σιγουριά.
        config.setSimilarity(new BM25Similarity()); 
        // -------------------------------------------------------------------------

        try (IndexWriter writer = new IndexWriter(dir, config)) {
            // Ορισμός τύπου πεδίου για το "More Like This" 
            // Χρειαζόμαστε να αποθηκεύουμε τα Term Vectors (διανύσματα όρων)
            FieldType typeWithVectors = new FieldType(TextField.TYPE_STORED);
            typeWithVectors.setStoreTermVectors(true);
            typeWithVectors.setIndexOptions(IndexOptions.DOCS_AND_FREQS_AND_POSITIONS);
            typeWithVectors.freeze();

            for (MyDocument docData : docs) {
                Document doc = new Document();

                // ID: Το αποθηκεύουμε (Stored) αλλά δεν το αναλύουμε (StringField)
                doc.add(new StringField("id", docData.getId(), Field.Store.YES));

                // Τίτλος 
                doc.add(new Field("title", docData.getTitle(), typeWithVectors));

                // Συγγραφείς 
                doc.add(new Field("author", docData.getAuthor(), typeWithVectors));

                // Σύνοψη/Abstract (Εδώ γίνεται η κύρια δουλειά) 
                doc.add(new Field("abstract", docData.getAbstractText(), typeWithVectors));
                
                // Δημιουργία ενός ενιαίου πεδίου "contents" που τα περιέχει όλα
                // Αυτό βοηθάει στην αναζήτηση αν ο χρήστης δεν ορίσει πεδίο
                String fullContent = docData.getTitle() + " " + docData.getAuthor() + " " + docData.getAbstractText();
                doc.add(new Field("contents", fullContent, typeWithVectors));

                writer.addDocument(doc);
            }
        }
        System.out.println("Indexing completed successfully. Total docs: " + docs.size());
    }
}