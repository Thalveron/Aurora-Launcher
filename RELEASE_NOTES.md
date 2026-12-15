Aurora Launcher v0.4.105

- 播放卡片与全屏播放器频谱：优先使用 Aurora 音乐广播的音频会话 ID 创建 Visualizer，在 NVIDIA SHIELD 等 Dolby/HDMI 直通设备上也能拿到真实 PCM 频谱。
- 音乐没有广播会话 ID（旧版音乐 App）时仍回退到全局输出，行为不变。
- 会话变化或音乐 App 重启后自动重建 Visualizer。
