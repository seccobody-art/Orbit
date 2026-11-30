package dev.orbit;

public final class SoonPage implements OrbitPage {

    private final String id;
    private final String title;
    private final String[] planned;

    public SoonPage(String id, String title, String... planned) {
        this.id = id;
        this.title = title;
        this.planned = planned;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public String[] planned() {
        return planned;
    }
}
