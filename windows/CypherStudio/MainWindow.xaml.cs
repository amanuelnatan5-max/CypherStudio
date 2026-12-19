using Microsoft.Win32;
using System.Diagnostics;
using System.IO;
using System.Net.Http;
using System.Windows;
using System.Windows.Media.Imaging;
using System.Windows.Threading;

namespace CypherStudio;

public partial class MainWindow : Window
{
    private Process? _ffmpeg;
    private readonly DispatcherTimer _timer = new() { Interval = TimeSpan.FromSeconds(1) };
    private int _seconds;
    private string _folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.MyVideos), "CypherStudio");
    private string _lastFfmpegError = "";
    private CancellationTokenSource? _cameraCts;
    private static readonly HttpClient CameraHttp = new() { Timeout = Timeout.InfiniteTimeSpan };

    public MainWindow()
    {
        InitializeComponent();
        Directory.CreateDirectory(_folder);
        FolderPath.Text = _folder;
        _timer.Tick += (_, _) => { _seconds++; TimerText.Text = TimeSpan.FromSeconds(_seconds).ToString(@"hh\:mm\:ss"); };
        Closed += (_, _) => { StopRecording(); StopPhoneCamera(); };
    }

    private void ChooseFolder_Click(object sender, RoutedEventArgs e)
    {
        var dialog = new OpenFolderDialog { Title = "Choose recording folder" };
        if (dialog.ShowDialog() == true) { _folder = dialog.FolderName; FolderPath.Text = _folder; }
    }

    private async void ConnectPhone_Click(object sender, RoutedEventArgs e)
    {
        StopPhoneCamera();
        var ip = PhoneIpBox.Text.Trim();
        if (string.IsNullOrWhiteSpace(ip)) { PhoneStatus.Text = "Enter the phone IP address."; return; }
        _cameraCts = new CancellationTokenSource();
        var token = _cameraCts.Token;
        ConnectPhoneButton.IsEnabled = false;
        PhoneStatus.Text = "Connecting...";
        try
        {
            using var response = await CameraHttp.GetAsync($"http://{ip}:8080/", HttpCompletionOption.ResponseHeadersRead, token);
            response.EnsureSuccessStatusCode();
            using var stream = await response.Content.ReadAsStreamAsync(token);
            PhoneStatus.Text = "Connected • live camera";
            await ReadMjpegStream(stream, token);
        }
        catch (OperationCanceledException) { }
        catch (Exception ex) { PhoneStatus.Text = "Connection failed: " + ex.Message; }
        finally
        {
            ConnectPhoneButton.IsEnabled = true;
            if (_cameraCts?.Token == token && !token.IsCancellationRequested)
                PhoneStatus.Text = "Camera stream ended.";
        }
    }

    private async Task ReadMjpegStream(Stream stream, CancellationToken token)
    {
        while (!token.IsCancellationRequested)
        {
            var headerBytes = new List<byte>(256);
            int matched = 0;
            while (matched < 4)
            {
                int value = await ReadByteAsync(stream, token);
                if (value < 0) throw new EndOfStreamException("Phone stream ended.");
                byte b = (byte)value;
                headerBytes.Add(b);
                matched = matched switch
                {
                    0 when b == 13 => 1,
                    1 when b == 10 => 2,
                    2 when b == 13 => 3,
                    3 when b == 10 => 4,
                    _ when b == 13 => 1,
                    _ => 0
                };
                if (headerBytes.Count > 4096) throw new InvalidDataException("Invalid MJPEG headers.");
            }
            string header = System.Text.Encoding.ASCII.GetString(headerBytes.ToArray());
            var line = header.Split("\r\n", StringSplitOptions.RemoveEmptyEntries)
                .FirstOrDefault(s => s.StartsWith("Content-Length:", StringComparison.OrdinalIgnoreCase));
            if (line == null) continue;
            if (!int.TryParse(line[(line.IndexOf(':') + 1)..].Trim(), out int length) || length < 1 || length > 3_000_000)
                throw new InvalidDataException("Invalid frame size.");
            byte[] jpeg = new byte[length];
            int offset = 0;
            while (offset < length)
            {
                int read = await stream.ReadAsync(jpeg.AsMemory(offset, length-offset), token);
                if (read == 0) throw new EndOfStreamException("Phone stream ended.");
                offset += read;
            }
            await Dispatcher.InvokeAsync(() =>
            {
                using var memory = new MemoryStream(jpeg);
                var bitmap = new BitmapImage();
                bitmap.BeginInit();
                bitmap.CacheOption = BitmapCacheOption.OnLoad;
                bitmap.StreamSource = memory;
                bitmap.EndInit();
                bitmap.Freeze();
                CameraPreview.Source = bitmap;
            });
            // Consume the CRLF after each JPEG frame.
            await ReadByteAsync(stream, token);
            await ReadByteAsync(stream, token);
        }
    }

    private static async Task<int> ReadByteAsync(Stream stream, CancellationToken token)
    {
        byte[] one = new byte[1];
        int count = await stream.ReadAsync(one.AsMemory(), token);
        return count == 0 ? -1 : one[0];
    }

    private void StopPhoneCamera()
    {
        _cameraCts?.Cancel();
        _cameraCts?.Dispose();
        _cameraCts = null;
        CameraPreview.Source = null;
        PhoneStatus.Text = "Not connected";
        ConnectPhoneButton.IsEnabled = true;
    }

    private void Record_Click(object sender, RoutedEventArgs e)
    {
        if (_ffmpeg is { HasExited: false }) return;
        var ffmpeg = Path.Combine(AppContext.BaseDirectory, "ffmpeg.exe");
        if (!File.Exists(ffmpeg)) { MessageText.Text = "ffmpeg.exe is missing."; return; }
        Directory.CreateDirectory(_folder);
        var output = Path.Combine(_folder, $"PC-{DateTime.Now:yyyyMMdd-HHmmss}.mp4");
        var args = $"-hide_banner -loglevel warning -y -f gdigrab -framerate 20 -i desktop -c:v libx264 -preset ultrafast -pix_fmt yuv420p -crf 24 \"{output}\"";
        try
        {
            _lastFfmpegError = "";
            _ffmpeg = new Process { StartInfo = new ProcessStartInfo(ffmpeg, args) {
                UseShellExecute = false, CreateNoWindow = true, RedirectStandardError = true, RedirectStandardInput = true
            }, EnableRaisingEvents = true };
            _ffmpeg.ErrorDataReceived += (_, e) => { if (!string.IsNullOrWhiteSpace(e.Data)) _lastFfmpegError = e.Data; };
            _ffmpeg.Start(); _ffmpeg.BeginErrorReadLine();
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
            try { _ffmpeg.StandardInput.WriteLine("q"); _ffmpeg.StandardInput.Flush(); stoppedCleanly = _ffmpeg.WaitForExit(30000);
                if (!stoppedCleanly) { _lastFfmpegError = "FFmpeg did not finish within 30 seconds."; try { _ffmpeg.Kill(true); } catch { } }
            }
            catch (Exception ex) { stoppedCleanly = false; _lastFfmpegError = ex.Message; }
        }
        _ffmpeg?.Dispose(); _ffmpeg = null;
        if (IsLoaded) { RecordButton.IsEnabled = true; StopButton.IsEnabled = false; CaptureStatus.Text = "Ready";
            MessageText.Text = !stoppedCleanly ? "Recording may be incomplete: " + _lastFfmpegError :
                string.IsNullOrWhiteSpace(_lastFfmpegError) ? "Recording saved." : "FFmpeg: " + _lastFfmpegError; }
    }
}