package com.micheanl.netcraftmod.client.gui;

import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.gui.Slices.Part;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class Looks extends SimplePreparableReloadListener<Map<String, Map<String, Slices>>> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Netcraft.MODID, "hud_looks");
    public static final Looks INSTANCE = new Looks();
    private static final Identifier SOURCE = Identifier.fromNamespaceAndPath(Netcraft.MODID, "ui/yycommon.looknfeel");
    private static final Identifier BACKGROUNDS = Identifier.fromNamespaceAndPath(Netcraft.MODID, "ui/yyautobg.looknfeel");
    private static final Map<String, Set<String>> SECTIONS = Map.ofEntries(
            Map.entry("YYCommon/ToolBarItemBg", Set.of("normal", "pushed")),
            Map.entry("YYCommon/ToolProgressBar", Set.of("progress_bg", "progress")),
            Map.entry("YYCommon/ExpProgressBar", Set.of("progress_bg", "progress")),
            Map.entry("YYCommon/HpProgressBar", Set.of("progress_bg", "progress")),
            Map.entry("YYCommon/HungerProgressBar", Set.of("progress_bg", "progress")),
            Map.entry("YYCommon/FriendChannelBg", Set.of("frame")),
            Map.entry("YYCommon/EnterBg", Set.of("frame")),
            Map.entry("BrownButtonImageBL", Set.of("normal")),
            Map.entry("YellowButtonImageBL", Set.of("normal")),
            Map.entry("RedButtonImage", Set.of("normal", "disabled")),
            Map.entry("GreenButtonImage", Set.of("normal")),
            Map.entry("BlueButtonImage", Set.of("normal")),
            Map.entry("YellowButtonImage", Set.of("normal")),
            Map.entry("MallTabButtonImage", Set.of("normal", "pushed")),
            Map.entry("YYCommon/CommonBG", Set.of("frame")),
            Map.entry("YYCommon/CommonYellowBG", Set.of("frame")),
            Map.entry("YYCommon/CraftPanel", Set.of("frame")),
            Map.entry("YYCommon/PopTipBg", Set.of("frame")),
            Map.entry("YYCommon/MallInfoPanel", Set.of("frame")),
            Map.entry("YYCommon/MallSkinItemBg", Set.of("frame")),
            Map.entry("YYCommon/InvBg", Set.of("normal", "pushed"))
    );
    private Map<String, Map<String, Slices>> frames = Map.of();
    private int revision;

    private Looks() {
    }

    Map<String, Slices> frames(String type) {
        return frames.getOrDefault(type, Map.of());
    }

    int revision() {
        return revision;
    }

    @Override
    protected Map<String, Map<String, Slices>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        XMLInputFactory factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        try (InputStream input = manager.open(SOURCE); InputStream backgrounds = manager.open(BACKGROUNDS)) {
            return read(factory, input, backgrounds, sprite -> {
                Identifier texture = sprite.withPath("textures/gui/sprites/" + sprite.getPath() + ".png");
                try (InputStream png = manager.open(texture)) {
                    return size(png);
                }
            });
        } catch (IOException | XMLStreamException | IllegalArgumentException exception) {
            throw new IllegalStateException("Cannot read HUD widget looks", exception);
        }
    }

    @Override
    protected void apply(Map<String, Map<String, Slices>> prepared, ResourceManager manager, ProfilerFiller profiler) {
        frames = prepared;
        revision++;
    }

    static Map<String, Map<String, Slices>> read(XMLInputFactory factory, InputStream input, InputStream backgrounds, ImageSizes sizes)
            throws IOException, XMLStreamException {
        Map<String, Map<String, Slices>> widgets = new HashMap<>();
        readDocument(factory, input, sizes, widgets);
        readDocument(factory, backgrounds, sizes, widgets);
        for (Map.Entry<String, Set<String>> entry : SECTIONS.entrySet()) {
            Map<String, Slices> frames = widgets.get(entry.getKey());
            if (frames == null || !frames.keySet().equals(entry.getValue())) {
                throw new IOException("Missing CEGUI HUD imagery on " + entry.getKey());
            }
        }
        widgets.replaceAll((name, frames) -> Map.copyOf(frames));
        return Map.copyOf(widgets);
    }

    private static void readDocument(XMLInputFactory factory, InputStream input, ImageSizes sizes,
            Map<String, Map<String, Slices>> widgets) throws IOException, XMLStreamException {
        XMLStreamReader xml = factory.createXMLStreamReader(input);
        String widget = "";
        String section = "";
        EnumMap<Part, Identifier> images = null;
        try {
            while (xml.hasNext()) {
                int event = xml.next();
                if (event == XMLStreamConstants.START_ELEMENT) {
                    switch (xml.getLocalName()) {
                        case "WidgetLook" -> widget = xml.getAttributeValue(null, "name");
                        case "ImagerySection" -> section = xml.getAttributeValue(null, "name");
                        case "FrameComponent" -> {
                            Set<String> sections = SECTIONS.get(widget);
                            if (sections != null && sections.contains(section)) {
                                images = new EnumMap<>(Part.class);
                            }
                        }
                        case "Image" -> {
                            if (images != null) {
                                images.put(Part.valueOf(xml.getAttributeValue(null, "component")),
                                        Art.sprite(xml.getAttributeValue(null, "name")));
                            }
                        }
                        default -> { }
                    }
                } else if (event == XMLStreamConstants.END_ELEMENT) {
                    if (images != null && xml.getLocalName().equals("FrameComponent")) {
                        if (images.size() != Part.values().length) {
                            throw new IOException("Incomplete HUD frame " + widget + "/" + section);
                        }
                        Size upperLeft = sizes.size(images.get(Part.TopLeftCorner));
                        Size upperRight = sizes.size(images.get(Part.TopRightCorner));
                        Size lowerLeft = sizes.size(images.get(Part.BottomLeftCorner));
                        Slices slices = new Slices(images, upperLeft.width, upperLeft.height, upperRight.width, lowerLeft.height);
                        widgets.computeIfAbsent(widget, ignored -> new HashMap<>()).put(section, slices);
                        images = null;
                    } else if (xml.getLocalName().equals("ImagerySection")) {
                        section = "";
                    } else if (xml.getLocalName().equals("WidgetLook")) {
                        widget = "";
                    }
                }
            }
        } finally {
            xml.close();
        }
    }

    static Size size(InputStream input) throws IOException {
        DataInputStream png = new DataInputStream(input);
        if (png.readLong() != 0x89504E470D0A1A0AL || png.readInt() != 13 || png.readInt() != 0x49484452) {
            throw new IOException("Invalid HUD PNG header");
        }
        int width = png.readInt();
        int height = png.readInt();
        if (width <= 0 || height <= 0) {
            throw new IOException("Invalid HUD PNG size");
        }
        return new Size(width, height);
    }

    interface ImageSizes {
        Size size(Identifier image) throws IOException;
    }

    record Size(int width, int height) {
    }
}
