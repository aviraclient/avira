package avira.screens.modern;

abstract class MenuPage {

    final ModernMenu m;

    MenuPage(ModernMenu m) {
        this.m = m;
    }

    void open() {
    }

    void close() {
    }

    abstract void draw(int mouseX, int mouseY);

    abstract void click(int mouseX, int mouseY);

    boolean mousePressed(int mouseX, int mouseY, int button) {
        return false;
    }

    void drag(int mouseX, int mouseY) {
    }

    void release() {
    }

    void wheel(int mouseX, int mouseY, int direction) {
    }

    boolean key(char typedChar, int keyCode) {
        return false;
    }
}
