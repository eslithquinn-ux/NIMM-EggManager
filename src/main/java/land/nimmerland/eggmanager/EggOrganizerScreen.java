package land.nimmerland.eggmanager;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class EggOrganizerScreen extends Screen {
    private final Screen parent;
    private final List<EggOrganization.Entry> entries;
    private EggOrganization.Sort sort = EggOrganization.Sort.SPECIES;
    private int page;
    private boolean grouped = true;
    public EggOrganizerScreen(Screen parent, List<EggOrganization.Entry> entries) {
        super(Component.literal("Egg Organizer"));
        this.parent = parent;
        this.entries = List.copyOf(entries);
    }
    @Override protected void init() {
        int x = width / 2;
        addRenderableWidget(Button.builder(Component.literal("Sort: " + sort), b -> {
            var values = EggOrganization.Sort.values();
            sort = values[(sort.ordinal()+1)%values.length];
            b.setMessage(Component.literal("Sort: " + sort)); page = 0;
        }).bounds(x-145, 30, 140, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Grouped"), b -> {
            grouped = !grouped; page = 0;
            b.setMessage(Component.literal(grouped ? "Grouped" : "Individual"));
        }).bounds(x+5,30,140,20).build());
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0,page-1)).bounds(x-145,height-30,45,20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose()).bounds(x-50,height-30,100,20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> page++).bounds(x+100,height-30,45,20).build());
    }
    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0,0,width,height,0xF0202028);
        super.render(g,mx,my,delta);
        g.drawCenteredString(font,title,width/2,12,0xFFFFFFFF);
        if (!EggManager.inspectionAllowed()) return;
        var sorted = EggOrganization.sorted(entries,sort);
        List<String> rows = grouped ? EggOrganization.groups(sorted).stream()
            .map(e -> e.key().species()+" | "+e.key().kind()+" | x"+e.count()).toList()
            : sorted.stream().map(e -> e.species()+" | "+e.kind()+" | x"+e.count()+" | "+(e.ticks()==null?"?":(e.ticks().longValue()+19)/20+"s")).toList();
        int perPage = Math.max(1,(height-100)/14);
        int pages = Math.max(1,(rows.size()+perPage-1)/perPage);
        page = Math.min(page,pages-1);
        for(int i=page*perPage;i<Math.min(rows.size(),(page+1)*perPage);i++)
            g.drawCenteredString(font,rows.get(i),width/2,60+(i-page*perPage)*14,0xFFFFFFFF);
        g.drawCenteredString(font,"Snapshot | "+(page+1)+"/"+pages,width/2,height-44,0xFFAAAAAA);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}
