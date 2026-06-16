package net.mision_thi.nbttooltips.tooltips;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.mision_thi.nbttooltips.config.ModConfigs;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static net.mision_thi.nbttooltips.NBTtooltipsMod.client;

public class TooltipChanger {
    /**
     * implemented in mixins to make this equal to any owner. used by NBT_OPS_UNLIMITED
     */
    public static final HolderOwner<?> ALL_EQUALITY_OWNER = new HolderOwner<>() {
        @Override
        public boolean canSerializeIn(HolderOwner<Object> other) {
            return true;
        }
    };
    /**
     * for encoding unlimited data into NbtElement for getNBT methods
     */
    private static final RegistryOps<Tag> NBT_OPS_UNLIMITED = RegistryOps.create(NbtOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
        private final RegistryOps.RegistryInfo<?> INFO = new RegistryOps.RegistryInfo<>(ALL_EQUALITY_OWNER, null, null);

        @Override
        public <T> Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> registryRef) {
            //noinspection unchecked
            return Optional.of((RegistryOps.RegistryInfo<T>) INFO);
        }

    });

    public static void Main(ItemStack itemStack, List<Component> list) {

        /*
            Recreate the normal NBT text.
            With that NBT text recreated, we can find the index of the text.
            After we found it we remove it and keep the index stored in the `index` variable.
        */
        Component findText = Component.translatable("item.components", itemStack.getComponents().size()).withStyle(ChatFormatting.DARK_GRAY);
        int index = list.indexOf(findText);
        if (index == -1) index = Math.max(0, list.size() - 1);
        else list.remove(index);

        // build the nbt text
        NbtTextBuilder builder = new NbtTextBuilder();
        builder.append(Component.translatable("item.nbt_tags.nbttooltips").withStyle(ChatFormatting.DARK_GRAY));
        try {
            builder.buildElement(DataComponentPatch.CODEC.encodeStart(NBT_OPS_UNLIMITED, itemStack.getComponentsPatch()).getOrThrow());
            list.addAll(index, builder.build());
        } catch (Throwable ignored) {
            builder.buildElement(DataComponentPatch.CODEC.encodeStart(NBT_OPS_UNLIMITED, itemStack.getComponentsPatch()
                .forget(componentType -> {
                    if (componentType.equals(DataComponents.EQUIPPABLE)) {
                        list.add(Component.literal("Broken component:").withStyle(ChatFormatting.GRAY));
                        for (String s : itemStack.get(DataComponents.EQUIPPABLE).toString().replaceAll("(!?)minecraft:", "$1mc:").split("(?<=\\G.{" + 50 + "})")) {
                            list.add(Component.literal(s).withStyle(ChatFormatting.RED));
                        }
                        return true;
                    }
                    return false;
                })).getOrThrow());
            list.addAll(index, builder.build());
        }
    }

    /**
     * @author aMelonRind
     */
    private static class NbtTextBuilder {
        private static final Set<List<String>> textPaths = Set.of(
                List.of("minecraft:custom_data", "display", "Name"),
                List.of("minecraft:custom_data", "display", "Lore", "[]"),
                List.of("minecraft:custom_name"),
                List.of("minecraft:lore", "[]")
        );

        private final int SPACE_WIDTH = client.font.width(" ");
        // config
        private final int lineStep = Math.min(ModConfigs.LINE_LIMIT * 6, client.getWindow().getGuiScaledWidth() - 80);
        private final ChatFormatting stringColour = colour(ModConfigs.STRING_COLOUR);
        private final ChatFormatting quotationColour = colour(ModConfigs.QUOTATION_COLOUR);
        private final ChatFormatting separationColour = colour(ModConfigs.SEPARATION_COLOUR);
        private final ChatFormatting integerColour = colour(ModConfigs.INTEGER_COLOUR);
        private final ChatFormatting typeColour = colour(ModConfigs.TYPE_COLOUR);
        private final ChatFormatting fieldColour = colour(ModConfigs.FIELD_COLOUR);
        private final ChatFormatting lstringColour = colour(ModConfigs.LSTRING_COLOUR);

        private final Component SINGLE_QUOTE = Component.literal("'").withStyle(quotationColour);
        private final Component DOUBLE_QUOTE = Component.literal("\"").withStyle(quotationColour);
        private final Component LSTRING = Component.empty().append(DOUBLE_QUOTE).append(Component.literal("....").withStyle(lstringColour)).append(DOUBLE_QUOTE);

        private final Component INDENT = Component.literal("     ");
        private final Component SPACE = Component.literal(" ").withStyle(separationColour);
        private final Component BRACKET_START = Component.literal("{").withStyle(separationColour);
        private final Component BRACKET_END = Component.literal("}").withStyle(separationColour);
        private final Component SQUARE_BRACKET_START = Component.literal("[").withStyle(separationColour);
        private final Component SQUARE_BRACKET_END = Component.literal("]").withStyle(separationColour);
        private final Component SEPARATOR = Component.literal(",").withStyle(separationColour);
        private final Component COLON = Component.literal(":").withStyle(separationColour);
        private final Component SEMICOLON = Component.literal(";").withStyle(separationColour);

        private final Component BYTE = Component.literal("b").withStyle(typeColour);
        private final Component SHORT = Component.literal("s").withStyle(typeColour);
        private final Component INTEGER = Component.literal("I").withStyle(typeColour);
        private final Component LONG = Component.literal("L").withStyle(typeColour);
        private final Component FLOAT = Component.literal("f").withStyle(typeColour);

        private final Stack<String> stack = new Stack<>();
        private final List<List<Component>> list = new ArrayList<>();
        private List<Component> currentLine; // should always be list[-1]
        private int column = 0;
        private boolean doSpace = false;
        private boolean ignoreNextSeparator = false;
        @Nullable
        private List<Component> groups = null;

        @Contract(pure = true)
        private static ChatFormatting colour(@NotNull String colour) {
            return switch (colour) {
                case "black" -> ChatFormatting.BLACK;
                case "dark_blue" -> ChatFormatting.DARK_BLUE;
                case "dark_green" -> ChatFormatting.DARK_GREEN;
                case "dark_aqua" -> ChatFormatting.DARK_AQUA;
                case "dark_red" -> ChatFormatting.DARK_RED;
                case "dark_purple" -> ChatFormatting.DARK_PURPLE;
                case "gold" -> ChatFormatting.GOLD;
                case "gray" -> ChatFormatting.GRAY;
                case "dark_gray" -> ChatFormatting.DARK_GRAY;
                case "blue" -> ChatFormatting.BLUE;
                case "green" -> ChatFormatting.GREEN;
                case "aqua" -> ChatFormatting.AQUA;
                case "red" -> ChatFormatting.RED;
                case "light_purple" -> ChatFormatting.LIGHT_PURPLE;
                case "yellow" -> ChatFormatting.YELLOW;
                default -> ChatFormatting.WHITE;
            };
        }

        private static @NotNull Component joinTexts(@NotNull List<Component> texts) {
            MutableComponent text = Component.empty();
            for (Component sub : texts) text.append(sub);
            return text;
        }

        private NbtTextBuilder() {
            nextLine();
        }

        private void nextLine() {
            list.add(currentLine = new ArrayList<>());
            column = 0;
        }

        private void groupStart() {
            groups = new ArrayList<>();
        }

        private void groupEnd() {
            if (groups != null) {
                Component text = joinTexts(groups);
                groups = null;
                append(text);
            }
        }

        private NbtTextBuilder appendNoLineBreak(Component text) {
            return append(text, false);
        }

        private NbtTextBuilder append(Component text) {
            return append(text, true);
        }

        private NbtTextBuilder append(Component text, boolean checkLineBreak) {
            if (groups != null) {
                groups.add(text);
                return this;
            }
            int length = client.font.width(text);
            if (checkLineBreak && column + (doSpace ? SPACE_WIDTH : 0) + length >= lineStep) {
                nextLine();
                currentLine.add(INDENT);
            }
            if (doSpace) {
                if (column != 0) {
                    currentLine.add(SPACE);
                    column += SPACE_WIDTH;
                }
                doSpace = false;
            }
            currentLine.add(text);
            column += length;
            return this;
        }

        private NbtTextBuilder appendRaw(String str, ChatFormatting format) {
            return append(Component.literal(str).withStyle(format));
        }

        private void appendField(String str) {
            appendRaw(str, fieldColour).appendNoLineBreak(COLON).space();
        }

        private void arrayHeader(Component type) {
            appendNoLineBreak(SQUARE_BRACKET_START)
                    .appendNoLineBreak(type)
                    .appendNoLineBreak(SEMICOLON)
                    .space()
                    .ignoreNextSeparator();
        }

        private void appendString(String str) {
            str = StringTag.quoteAndEscape(str);
            if (client.font.width(str) >= lineStep) append(LSTRING);
            else {
                Component quote = str.charAt(0) == '\'' ? SINGLE_QUOTE : DOUBLE_QUOTE;
                append(Component.empty()
                        .append(quote)
                        .append(Component.literal(str.substring(1, str.length() - 1)).withStyle(stringColour))
                        .append(quote)
                );
            }
        }

        private NbtTextBuilder space() {
            if (groups == null) {
                doSpace = true;
            } else {
                groups.add(SPACE);
            }
            return this;
        }

        private void ignoreNextSeparator() {
            ignoreNextSeparator = true;
        }

        private NbtTextBuilder separator() {
            if (ignoreNextSeparator) {
                ignoreNextSeparator = false;
                return this;
            }
            return appendNoLineBreak(SEPARATOR).space();
        }

        private void appendNumber(String str) {
            append(Component.literal(str).withStyle(integerColour));
        }

        private void appendNumber(String str, Component unit) {
            append(Component.empty().append(str).withStyle(integerColour).append(unit));
        }

        private void append(byte num) {
            appendNumber(Byte.toString(num), BYTE);
        }

        private void append(short num) {
            appendNumber(Short.toString(num), SHORT);
        }

        private void append(int num) {
            appendNumber(Integer.toString(num));
        }

        private void append(long num) {
            appendNumber(Long.toString(num), LONG);
        }

        private void append(float num) {
            appendNumber(Float.toString(num), FLOAT);
        }

        private void append(double num) {
            appendNumber(Double.toString(num));
        }

        public void buildElement(Tag element) {
            if (element == null) {
                appendRaw("null", typeColour);
                return;
            }
            switch (element.getId()) {
                case Tag.TAG_BYTE -> append(((ByteTag) element).byteValue());
                case Tag.TAG_SHORT -> append(((ShortTag) element).shortValue());
                case Tag.TAG_INT -> append(((IntTag) element).intValue());
                case Tag.TAG_LONG -> append(((LongTag) element).longValue());
                case Tag.TAG_FLOAT -> append(((FloatTag) element).floatValue());
                case Tag.TAG_DOUBLE -> append(((DoubleTag) element).doubleValue());
                //case NbtElement.NUMBER_TYPE -> appendNumber(((AbstractNbtNumber) element).numberValue().toString());
                case Tag.TAG_STRING -> appendString(textPaths.contains(stack)
                        ? element.asString().get().replaceAll("(?<=[,{])\"(?:bold|italic|underlined|strikethrough|obfuscated)\":false,", "").replaceAll(",\"underlined\":false(?=})", "")
                        : element.asString().get());
                case Tag.TAG_COMPOUND -> {
                    CompoundTag compound = (CompoundTag) element;
                    appendNoLineBreak(BRACKET_START).ignoreNextSeparator();
                    for (String key : compound.keySet()) {
                        Tag e = compound.get(key.replace("!",""));
                        separator();
                        if (e instanceof NumericTag) groupStart();
                        appendField(key.replaceFirst("^(!?)minecraft:", "$1mc:"));
                        stack.push(key);
                        buildElement(e);
                        stack.pop();
                        groupEnd();
                    }
                    append(BRACKET_END);
                }
                case Tag.TAG_LIST -> {
                    appendNoLineBreak(SQUARE_BRACKET_START).ignoreNextSeparator();
                    stack.push("[]");
                    for (Tag e : (ListTag) element) {
                        separator().buildElement(e);
                    }
                    stack.pop();
                    append(SQUARE_BRACKET_END);
                }
                case Tag.TAG_BYTE_ARRAY -> {
                    arrayHeader(BYTE);
                    for (Tag e : (ByteArrayTag) element) {
                        separator().append(e.asByte().get());
                    }
                    append(SQUARE_BRACKET_END);
                }
                case Tag.TAG_INT_ARRAY -> {
                    arrayHeader(INTEGER);
                    for (Tag e : (IntArrayTag) element) {
                        separator().append(e.asInt().get());
                    }
                    append(SQUARE_BRACKET_END);
                }
                case Tag.TAG_LONG_ARRAY -> {
                    arrayHeader(LONG);
                    for (Tag e : (LongArrayTag) element) {
                        separator().append(e.asLong().get());
                    }
                    append(SQUARE_BRACKET_END);
                }
                case Tag.TAG_END -> appendRaw("end", typeColour);
                default -> appendRaw(element.asString().get(), ChatFormatting.RED);
            }
        }

        public List<Component> build() {
            return list.stream().map(NbtTextBuilder::joinTexts).toList();
        }

    }

}
