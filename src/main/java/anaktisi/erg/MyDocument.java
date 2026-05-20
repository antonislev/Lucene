package anaktisi.erg;

public class MyDocument {
    private String id;
    private String title = "";
    private String author = "";
    private String abstractText = "";

    public void setId(String id) { this.id = id; }
    public String getId() { return id; }
    
    public void setTitle(String title) { this.title = title; }
    public String getTitle() { return title; }
    
    public void setAuthor(String author) { this.author = author; }
    public String getAuthor() { return author; }
    
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }
    public String getAbstractText() { return abstractText; }
}