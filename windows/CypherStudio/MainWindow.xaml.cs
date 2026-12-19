using Microsoft.Win32;
using System.Diagnostics;
using System.IO;
using System.Windows;
using System.Windows.Threading;

namespace CypherStudio;

public partial class MainWindow : Window
{
    private Process? _ffmpeg;
    private readonly DispatcherTimer _timer = new() { Interval = TimeSpan.FromSeconds(1) };
    private int _seconds;
    private string _folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.MyVideos), "CypherStudio");
    private string _lastFfmpegError = "";

    public MainWindow()
    {
        InitializeComponent();
        Directory.CreateDirectory(_folder);
        FolderPath.Text = _folder;
        _timer.Tick += (_, _) => { _seconds++; TimerText.Text = TimeSpan.FromSeconds(_seconds).ToString(@"hh\:mm\:ss"); };
        Closed += (_, _) => StopRecording();
    }

    private void ChooseFolder_Click(object sender, RoutedEventArgs e)
    {
        var dialog = new OpenFolderDialog { Title = "Choose recording folder" };
        if (dialog.ShowDialog() == true) { _folder = dialog.FolderName; FolderPath.Text = _folder; }
    }

    private void Record_Click(object sender, RoutedEventArgs e)
    {
        if (_ffmpeg is { HasExited: false }) return;
        var ffmpeg = Path.Combine(AppContext.BaseDirectory, "ffmpeg.exe");
        if (!File.Exists(ffmpeg)) { MessageText.Text = "ffmpeg.exe is missing. Download the Windows artifact built by GitHub Actions."; return; }
        Directory.CreateDirectory(_folder);
        var output = Path.Combine(_folder, $"PC-{DateTime.Now:yyyyMMdd-HHmmss}.mp4");
        // Do not use +faststart here: normal MP4 finalization writes its index at the end.
        var args = $"-hide_banner -loglevel warning -y -f gdigrab -framerate 20 -i desktop -c:v libx264 -preset ultrafast -pix_fmt yuv420p -crf 24 \"{output}\"";
        try
        {
            _lastFfmpegError = "";
            _ffmpeg = new Process
            {
                StartInfo = new ProcessStartInfo(ffmpeg, args)
                {
                    UseShellExecute = false,
                    CreateNoWindow = true,
                    RedirectStandardError = true,
                    RedirectStandardInput = true
                },
                EnableRaisingEvents = true
            };
            _ffmpeg.ErrorDataReceived += (_, e) =>
            {
                if (!string.IsNullOrWhiteSpace(e.Data))
                    _lastFfmpegError = e.Data;
            };
            _ffmpeg.Start();
            _ffmpeg.BeginErrorReadLine();
            _seconds = 0; TimerText.Text = "00:00:00"; _timer.Start();
            RecordButton.IsEnabled = false; StopButton.IsEnabled = true;
            CaptureStatus.Text = "Recording"; MessageText.Text = "Saving PC screen to " + output;
        }
        catch (Exception ex) { MessageText.Text = "Could not start recording: " + ex.Message; }
    }

    private void Stop_Click(object sender, RoutedEventArgs e) => StopRecording();

    private void StopRecording()
    {
        _timer.Stop();
        bool stoppedCleanly = true;
        if (_ffmpeg is { HasExited: false })
        {
            try
            {
                _ffmpeg.StandardInput.WriteLine("q");
                _ffmpeg.StandardInput.Flush();
                // Give FFmpeg enough time to finish encoding and write the MP4 index.
                stoppedCleanly = _ffmpeg.WaitForExit(30000);
                if (!stoppedCleanly)
                {
                    _lastFfmpegError = "FFmpeg did not finish within 30 seconds. The recording may be incomplete.";
                    try { _ffmpeg.Kill(true); } catch { }
                }
            }
            catch (Exception ex)
            {
                stoppedCleanly = false;
                _lastFfmpegError = ex.Message;
            }
        }
        _ffmpeg?.Dispose(); _ffmpeg = null;
        if (IsLoaded)
        {
            RecordButton.IsEnabled = true; StopButton.IsEnabled = false;
            CaptureStatus.Text = "Ready";
            MessageText.Text = !stoppedCleanly
                ? "Recording may be incomplete: " + _lastFfmpegError
                : string.IsNullOrWhiteSpace(_lastFfmpegError) ? "Recording saved." : "FFmpeg: " + _lastFfmpegError;
        }
    }
}
