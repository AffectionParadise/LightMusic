package net.doge.ui.shell.navigation;

import net.doge.ui.typography.SwingText;
import net.doge.ui.typography.Fonts;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;

public class ChangePaneButton extends BaseButton {
    private final CustomLabel titleLabel = new CustomLabel();
    private final CustomLabel artistLabel = new CustomLabel();
    private final CustomLabel statusLabel = new CustomLabel();
    private final OpacityTransition statusReveal = new OpacityTransition(this, this::refreshCard);
    private final int maximumWidth = ScaleUtil.scale(222);
    private final int minimumHeight = ScaleUtil.scale(52);
    private final int statusGap = ScaleUtil.scale(6);
    private final int lineGap = ScaleUtil.scale(2);
    private String title = "", artist = "", status = "", displayedStatus = "";
    private boolean coverOnly;
    private int titleWidth, artistWidth, statusWidth, titleHeight, artistHeight;

    public ChangePaneButton() {
        addMouseListener(new ChangePaneButtonMouseAdapter(this));
        setHorizontalAlignment(SwingConstants.LEADING);
        setIconTextGap(ScaleUtil.scale(10));
        artistLabel.setFont(Fonts.NORMAL_TINY);
        statusLabel.setFont(Fonts.NORMAL_TINY);
        artistLabel.setOpacity(0.75f);
        statusLabel.setOpacity(0.68f);
        for (CustomLabel label : new CustomLabel[]{titleLabel, artistLabel, statusLabel}) {
            label.setHorizontalAlignment(SwingConstants.LEADING);
            add(label);
        }
        setForeground(ThemeManager.target().text);
        updateTextColors();
        addPropertyChangeListener("foreground", e -> updateTextColors());
        addPropertyChangeListener("icon", e -> refreshCard());
        addPropertyChangeListener("border", e -> refreshCard());
    }

    private void updateTextColors() {
        Color color = getForeground();
        titleLabel.setForeground(color);
        artistLabel.setForeground(color);
        statusLabel.setForeground(color);
    }

    // 歌曲标题和艺术家各占一行，状态在标题旁保留退出动画所需的文本
    public void setTrackText(String title, String artist, String status) {
        if (this.title.equals(title) && this.artist.equals(artist) && this.status.equals(status)) return;
        if (!this.title.equals(title)) {
            this.title = title;
            titleWidth = measure(titleLabel, title);
            titleHeight = titleLabel.getPreferredSize().height;
        }
        if (!this.artist.equals(artist)) {
            this.artist = artist;
            artistWidth = measure(artistLabel, artist);
            artistHeight = artist.isEmpty() ? 0 : artistLabel.getPreferredSize().height;
        }
        if (!this.status.equals(status)) {
            this.status = status;
            if (!status.isEmpty()) {
                displayedStatus = status;
                statusWidth = measure(statusLabel, status);
            }
            statusReveal.transitionTo(!status.isEmpty());
        }
        getAccessibleContext().setAccessibleName((artist.isEmpty() ? title : title + " · " + artist)
                + (status.isEmpty() ? "" : " · " + status));
        refreshCard();
    }

    // 切换字族后同一首歌的文本宽高也需要重新测量
    public void refreshFont() {
        for (CustomLabel label : new CustomLabel[]{titleLabel, artistLabel, statusLabel})
            label.putClientProperty("trackLine", null);
        titleWidth = measure(titleLabel, title);
        titleHeight = titleLabel.getPreferredSize().height;
        artistWidth = measure(artistLabel, artist);
        artistHeight = artist.isEmpty() ? 0 : artistLabel.getPreferredSize().height;
        statusWidth = measure(statusLabel, displayedStatus);
        refreshCard();
    }

    private int measure(CustomLabel label, String text) {
        setLine(label, text);
        return text.isEmpty() ? 0 : label.getPreferredSize().width;
    }

    // 收缩时只展示可交互的封面，保留曲目信息用于提示、读屏和恢复完整布局。
    public void setCoverOnly(boolean value) {
        if (coverOnly == value) return;
        coverOnly = value;
        titleLabel.setVisible(!value);
        artistLabel.setVisible(!value);
        statusLabel.setVisible(!value);
        refreshCard();
    }

    private void refreshCard() {
        Insets insets = getInsets();
        Icon cover = getIcon();
        int baseWidth = insets.left + insets.right + (cover == null ? 0 : cover.getIconWidth() + getIconTextGap());
        if (coverOnly) {
            Dimension size = new Dimension(insets.left + insets.right + (cover == null ? 0 : cover.getIconWidth()),
                    Math.max(minimumHeight, insets.top + insets.bottom + (cover == null ? 0 : cover.getIconHeight())));
            updateCardSize(size, size);
            return;
        }
        int reserve = statusSpace(maximumWidth - baseWidth);
        int width = Math.min(maximumWidth, baseWidth + Math.max(titleWidth + reserve, artistWidth));
        int textHeight = titleHeight + artistHeight + (artistHeight == 0 ? 0 : lineGap);
        Dimension size = new Dimension(width, Math.max(minimumHeight, textHeight + insets.top + insets.bottom));
        int minimumText = Math.min(ScaleUtil.scale(52), Math.max(titleWidth, artistWidth));
        Dimension compactSize = new Dimension(Math.min(baseWidth + minimumText, width), size.height);
        updateCardSize(compactSize, size);
    }

    // 同步 BoxLayout 使用的三种尺寸，防止曲名变化撑宽已收起的卡片。
    private void updateCardSize(Dimension compactSize, Dimension size) {
        if (!compactSize.equals(getMinimumSize())) setMinimumSize(compactSize);
        if (!size.equals(getPreferredSize())) {
            setMaximumSize(size);
            setPreferredSize(size);
        }
        doLayout();
        repaint();
    }

    private int statusLimit(int available) {
        int room = available - Math.min(titleWidth, available / 2) - statusGap;
        return Math.min(statusWidth, Math.min(ScaleUtil.scale(92), Math.max(0, room)));
    }

    private int statusSpace(int available) {
        int limit = statusLimit(available);
        return limit == 0 ? 0 : Math.round((limit + statusGap) * statusReveal.getProgress());
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean resized = width != getWidth() || height != getHeight();
        super.setBounds(x, y, width, height);
        if (resized) doLayout();
    }

    @Override
    public void doLayout() {
        if (coverOnly) return;
        Insets insets = getInsets();
        Icon cover = getIcon();
        int x = insets.left + (cover == null ? 0 : cover.getIconWidth() + getIconTextGap());
        int width = Math.max(0, getWidth() - x - insets.right);
        int reserve = statusSpace(width);
        int titleRoom = width - reserve;
        setLine(titleLabel, titleWidth <= titleRoom ? title : SwingText.shortenLineToWidth(title, titleRoom, titleLabel));
        setLine(artistLabel, artistWidth <= width ? artist : SwingText.shortenLineToWidth(artist, width, artistLabel));
        int gap = artistHeight == 0 ? 0 : lineGap;
        int y = Math.max(0, (getHeight() - titleHeight - artistHeight - gap) / 2);
        int shownTitle = Math.min(titleRoom, titleLabel.getPreferredSize().width);
        titleLabel.setBounds(x, y, shownTitle, titleHeight);
        artistLabel.setBounds(x, y + titleHeight + gap, width, artistHeight);

        int limit = statusLimit(width);
        int statusOffset = Math.min(statusGap, reserve);
        int visibleStatus = Math.max(0, reserve - statusOffset);
        setLine(statusLabel, limit >= statusWidth ? displayedStatus
                : SwingText.shortenLineToWidth(displayedStatus, limit, statusLabel));
        statusLabel.setExtendedOpacity(statusReveal.getProgress());
        statusLabel.setBounds(x + shownTitle + statusOffset, y, visibleStatus, titleHeight);
    }

    private void setLine(CustomLabel label, String text) {
        if (text.equals(label.getClientProperty("trackLine"))) return;
        label.putClientProperty("trackLine", text);
        label.setText(SwingText.renderFontFallback(text, true, true));
    }

    // 和按钮 UI 使用相同的左边距及垂直居中规则。
    public Rectangle artworkBounds() {
        Icon icon = getIcon();
        if (icon == null) return new Rectangle();
        return new Rectangle(getInsets().left, (getHeight() - icon.getIconHeight()) / 2,
                icon.getIconWidth(), icon.getIconHeight());
    }

    public void transitionDrawMask(boolean drawMaskIncreasing) {
        if (getUI() instanceof ChangePaneButtonUI)
            ((ChangePaneButtonUI) getUI()).transitionDrawMask(drawMaskIncreasing);
    }
}
