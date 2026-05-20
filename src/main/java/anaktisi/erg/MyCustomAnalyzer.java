package anaktisi.erg;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.en.PorterStemFilter;
import org.apache.lucene.analysis.standard.StandardTokenizer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class MyCustomAnalyzer extends Analyzer {
    
    private CharArraySet stopWords;

    public MyCustomAnalyzer() throws IOException {
        // Φόρτωση των stopwords από το αρχείο common_words.txt 
        List<String> stopWordsList = Files.readAllLines(Paths.get("C:\\Users\\anton\\n" + //
                        "lp\\datathon\\results\\ErgasiaLucene\\common_words.txt"));
        this.stopWords = new CharArraySet(stopWordsList, true);
    }

    @Override
    protected TokenStreamComponents createComponents(String fieldName) {
        // 1. Tokenizer: Χωρίζει το κείμενο σε λέξεις
        StandardTokenizer tokenizer = new StandardTokenizer();
        
        // 2. LowerCase: Μετατροπή σε πεζά (πρακτική για normalization)
        TokenStream filter = new LowerCaseFilter(tokenizer);
        
        // 3. StopFilter: Αφαίρεση κοινών λέξεων 
        filter = new StopFilter(filter, stopWords);
        
        // 4. PorterStemFilter: Εφαρμογή του αλγορίθμου Porter 
        filter = new PorterStemFilter(filter);

        return new TokenStreamComponents(tokenizer, filter);
    }
}