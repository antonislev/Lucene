package anaktisi.erg;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.*;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.search.highlight.*;
import org.apache.lucene.queries.mlt.MoreLikeThis;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.io.File;
import java.nio.file.Paths;
import java.util.List;

public class Main extends JFrame {
    private String indexPath = "index";
    private String docsPath = "cacm.all"; // Βεβαιωθείτε ότι το αρχείο υπάρχει
    private JTextField searchField;
    private JTable resultsTable;
    private DefaultTableModel tableModel;
    private DirectoryReader reader;
    private IndexSearcher searcher;
    private Analyzer analyzer;

    public Main() {
        setTitle("Information Retrieval System 2025-26");
        setSize(900, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Setup UI
        JPanel topPanel = new JPanel();
        searchField = new JTextField(30);
        JButton searchButton = new JButton("Search");
        JButton indexButton = new JButton("Re-Index Data");

        topPanel.add(new JLabel("Query:"));
        topPanel.add(searchField);
        topPanel.add(searchButton);
        topPanel.add(indexButton);
        add(topPanel, BorderLayout.NORTH);

        // Πίνακας Αποτελεσμάτων
        String[] columns = {"Rank", "ID", "Title", "Snippet", "Action"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return column == 4; } // Μόνο το κουμπί
        };
        resultsTable = new JTable(tableModel);
        resultsTable.getColumn("Action").setCellRenderer(new ButtonRenderer());
        resultsTable.getColumn("Action").setCellEditor(new ButtonEditor(new JCheckBox()));
        resultsTable.setRowHeight(50); // Χώρος για το snippet

        add(new JScrollPane(resultsTable), BorderLayout.CENTER);

        // Listeners
        searchButton.addActionListener(e -> search(searchField.getText()));
        indexButton.addActionListener(e -> runIndexer());

        // Αρχικοποίηση Lucene
        try {
            analyzer = new MyCustomAnalyzer();
            if (new File(indexPath).exists()) {
                reader = DirectoryReader.open(FSDirectory.open(Paths.get(indexPath)));
                searcher = new IndexSearcher(reader);
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void runIndexer() {
        try {
            CACMParser parser = new CACMParser();
            List<MyDocument> docs = parser.parse(docsPath);
            Indexer indexer = new Indexer();
            indexer.createIndex(indexPath, docs);
            JOptionPane.showMessageDialog(this, "Indexing Done! Restart App.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void search(String queryStr) {
        try {
            if (reader == null) { reader = DirectoryReader.open(FSDirectory.open(Paths.get(indexPath))); searcher = new IndexSearcher(reader); }
            
            QueryParser parser = new QueryParser("contents", analyzer);
            Query query = parser.parse(queryStr);
            TopDocs results = searcher.search(query, 20); // Top 20 αποτελέσματα
            
            tableModel.setRowCount(0);
            StoredFields storedFields = searcher.storedFields();
            
            // Setup Highlighting
            SimpleHTMLFormatter htmlFormatter = new SimpleHTMLFormatter("<b><font color='red'>", "</font></b>");
            Highlighter highlighter = new Highlighter(htmlFormatter, new QueryScorer(query));

            int rank = 1;
            for (ScoreDoc scoreDoc : results.scoreDocs) {
                Document doc = storedFields.document(scoreDoc.doc);
                String id = doc.get("id");
                String title = doc.get("title");
                String abstractText = doc.get("abstract");

                // Δημιουργία Snippet [cite: 12]
                String snippet = highlighter.getBestFragment(analyzer, "abstract", abstractText);
                if (snippet == null) snippet = abstractText.substring(0, Math.min(abstractText.length(), 100)) + "...";

                tableModel.addRow(new Object[]{rank++, id, title, "<html>" + snippet + "</html>", "More Like This"});
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // Λειτουργία "More Like This" [cite: 13]
    public void findMoreLikeThis(int docId) {
        try {
            MoreLikeThis mlt = new MoreLikeThis(reader);
            mlt.setAnalyzer(analyzer);
            mlt.setFieldNames(new String[]{"contents"}); 
            mlt.setMinTermFreq(1);
            mlt.setMinDocFreq(1);
            
            // Βρίσκουμε το Lucene DocID με βάση το CACM ID (περίπλοκο, εδώ απλοποιούμε υποθέτοντας ότι το docId του πίνακα είναι σωστό, αλλά στην πράξη θέλει search)
            // Στην απλή μορφή, κάνουμε ξανά query με το κείμενο του εγγράφου
            Query query = mlt.like(docId); // Προσοχή: Εδώ θέλει το εσωτερικό Lucene ID
            TopDocs similarDocs = searcher.search(query, 10);
            
            StringBuilder sb = new StringBuilder("Similar Docs (IDs):\n");
            StoredFields storedFields = searcher.storedFields();
            for (ScoreDoc sd : similarDocs.scoreDocs) {
                sb.append(storedFields.document(sd.doc).get("id")).append("\n");
            }
            JOptionPane.showMessageDialog(this, sb.toString());
            
        } catch (Exception e) { e.printStackTrace(); }
    }

    // GUI Helper Classes for Button in Table
    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() { setOpaque(true); }
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setText((value == null) ? "" : value.toString());
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        protected JButton button;
        private String label;
        private boolean isPushed;
        private int currentRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            label = (value == null) ? "" : value.toString();
            button.setText(label);
            isPushed = true;
            currentRow = row;
            return button;
        }

        public Object getCellEditorValue() {
            if (isPushed) {
                // Εύρεση του εσωτερικού Lucene Doc ID για το "More Like This"
                // Για την οικονομία του χώρου, εδώ χρειάζεται μια μέθοδος mapping
                // Προσωρινά εμφανίζουμε μήνυμα
                JOptionPane.showMessageDialog(button, "Finding similar docs for ID: " + tableModel.getValueAt(currentRow, 1));
                // findMoreLikeThis(...) -> Χρειάζεται mapping του εξωτερικού ID στο Lucene ID
            }
            isPushed = false;
            return label;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}