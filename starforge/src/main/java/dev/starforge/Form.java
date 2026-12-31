package dev.starforge;

/** The four star creatures and the names of their two powers. */
public enum Form {
    TOLLKEEPER("Tollkeeper", "Shockwave toll", "Echo sight", 0xFFC58A3D),
    INKWELL("Inkwell", "Paint pool", "Ink dive", 0xFF6F72E0),
    DUSKMOTH("Duskmoth", "Sky leap", "Lantern flash", 0xFFB999EE),
    HILLSHELL("Hillshell", "Shell shield", "Living bridge", 0xFF7FBF66);

    public final String title;
    public final String first;
    public final String second;
    public final int color;

    Form(String title, String first, String second, int color) {
        this.title = title;
        this.first = first;
        this.second = second;
        this.color = color;
    }
}
