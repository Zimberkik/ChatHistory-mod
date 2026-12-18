package com.example.chathistory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

@Mod(modid = "chathistory", name = "Persistent Chat History", version = "1.1", clientSideOnly = true)
public class ChatHistoryMod {

    private static final List<String> history = new ArrayList<>();
    private static File historyFile;
    private static final int MAX_HISTORY = 100;
    private static boolean needsSync = true;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        historyFile = new File(event.getModConfigurationDirectory(), "ChatHistory.txt");
        loadHistory();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.gui instanceof GuiChat) {
            needsSync = true;
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.ingameGUI == null) return;

        GuiNewChat chatGUI = mc.ingameGUI.getChatGUI();
        if (chatGUI == null) return;

        try {
            List<String> sentMessages = ReflectionHelper.getPrivateValue(GuiNewChat.class, chatGUI, "field_146248_g", "sentMessages");

            if (needsSync) {
                // Аккуратно добавляем сохраненные команды в текущую сессию
                for (String cmd : history) {
                    sentMessages.remove(cmd); // Убираем дубликаты
                    sentMessages.add(cmd);
                }
                needsSync = false;
            }

            boolean changed = false;
            for (String msg : sentMessages) {
                // СОХРАНЯЕМ ТОЛЬКО КОМАНДЫ (начинаются с /)
                if (msg.startsWith("/") && !history.contains(msg)) {
                    history.add(msg);
                    changed = true;
                }
            }

            while (history.size() > MAX_HISTORY) {
                history.remove(0);
            }

            if (changed) {
                saveHistory();
            }

        } catch (Exception e) {
            // Ignore reflection errors
        }
    }

    private static void loadHistory() {
        if (!historyFile.exists()) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(historyFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isEmpty()) history.add(line);
            }
        } catch (IOException e) {
            System.err.println("[ChatHistory] Failed to read history file!");
        }
    }

    private static void saveHistory() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(historyFile))) {
            for (String msg : history) {
                writer.println(msg);
            }
        } catch (IOException e) {
            System.err.println("[ChatHistory] Failed to save history file!");
        }
    }
}