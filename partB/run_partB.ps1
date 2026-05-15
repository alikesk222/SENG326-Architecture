# =============================================================================
# SENG 326 — Part B: Performance & Scalability Measurement Script
# Downloads 5 real open-source Java projects, runs Checkstyle 3x each,
# records timing, and writes results to partB_results.csv
# =============================================================================

$JAVA     = "C:\Program Files\Java\jdk-21\bin\java.exe"
$JAR      = "$PSScriptRoot\..\checkstyle-13.2.0-all.jar"
$CONFIG   = "$PSScriptRoot\..\checkstyle-13.2.0\src\main\resources\google_checks.xml"
$PARTB    = $PSScriptRoot
$RUNS     = 3

# ---------------------------------------------------------------------------
# Project definitions: name, source-jar URL, extract dir, GitHub link
# ---------------------------------------------------------------------------
$projects = @(
    @{
        name    = "Google Gson 2.10.1"
        dir     = "$PARTB\proj1_gson"
        url     = "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.10.1/gson-2.10.1-sources.jar"
        github  = "https://github.com/google/gson"
    },
    @{
        name    = "Apache Commons IO 2.15.1"
        dir     = "$PARTB\proj2_commons_io"
        url     = "https://repo1.maven.org/maven2/commons-io/commons-io/2.15.1/commons-io-2.15.1-sources.jar"
        github  = "https://github.com/apache/commons-io"
    },
    @{
        name    = "Apache Commons Lang3 3.14.0"
        dir     = "$PARTB\proj3_commons_lang3"
        url     = "https://repo1.maven.org/maven2/org/apache/commons/commons-lang3/3.14.0/commons-lang3-3.14.0-sources.jar"
        github  = "https://github.com/apache/commons-lang"
    },
    @{
        name    = "Checkstyle 13.2.0"
        dir     = "$PSScriptRoot\..\checkstyle-13.2.0\src\main\java"
        url     = $null   # already downloaded
        github  = "https://github.com/checkstyle/checkstyle"
    },
    @{
        name    = "Jackson Databind 2.17.0"
        dir     = "$PARTB\proj5_jackson_databind"
        url     = "https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/2.17.0/jackson-databind-2.17.0-sources.jar"
        github  = "https://github.com/FasterXML/jackson-databind"
    }
)

# ---------------------------------------------------------------------------
# Helper: download and extract a source JAR
# ---------------------------------------------------------------------------
function Download-And-Extract($url, $destDir) {
    if (Test-Path $destDir) {
        $count = (Get-ChildItem $destDir -Recurse -Filter "*.java" | Measure-Object).Count
        if ($count -gt 0) {
            Write-Host "  [SKIP] Already extracted ($count .java files)" -ForegroundColor DarkGray
            return
        }
    }
    New-Item -ItemType Directory -Force -Path $destDir | Out-Null
    $jarPath = "$destDir\_sources.jar"
    Write-Host "  [DL] Downloading from Maven Central..." -ForegroundColor Cyan
    Invoke-WebRequest -Uri $url -OutFile $jarPath -UseBasicParsing
    Write-Host "  [EX] Extracting .java files..." -ForegroundColor Cyan
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($jarPath)
    foreach ($entry in $zip.Entries) {
        if ($entry.FullName -like "*.java") {
            $outPath = Join-Path $destDir $entry.FullName
            $outDir  = Split-Path $outPath -Parent
            New-Item -ItemType Directory -Force -Path $outDir | Out-Null
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $outPath, $true)
        }
    }
    $zip.Dispose()
    Remove-Item $jarPath -Force
}

# ---------------------------------------------------------------------------
# Step 1: Download projects
# ---------------------------------------------------------------------------
Write-Host "`n=== STEP 1: Downloading projects ===" -ForegroundColor Yellow
foreach ($p in $projects) {
    Write-Host "-> $($p.name)" -ForegroundColor White
    if ($p.url) {
        Download-And-Extract $p.url $p.dir
    } else {
        Write-Host "  [SKIP] Using existing source at $($p.dir)" -ForegroundColor DarkGray
    }
    $count = (Get-ChildItem $p.dir -Recurse -Filter "*.java" -ErrorAction SilentlyContinue | Measure-Object).Count
    Write-Host "  Java files: $count" -ForegroundColor Green
}

# ---------------------------------------------------------------------------
# Step 2: Run measurements
# ---------------------------------------------------------------------------
Write-Host "`n=== STEP 2: Running Checkstyle measurements ($RUNS runs each) ===" -ForegroundColor Yellow

$results = @()

foreach ($p in $projects) {
    Write-Host "`n-> $($p.name)" -ForegroundColor White

    $javaFiles = Get-ChildItem $p.dir -Recurse -Filter "*.java" -ErrorAction SilentlyContinue
    $fileCount = $javaFiles.Count
    Write-Host "   Files: $fileCount" -ForegroundColor Cyan

    if ($fileCount -eq 0) {
        Write-Host "   [WARN] No Java files found, skipping" -ForegroundColor Red
        continue
    }

    # Use directory path — avoids Windows command-line length limit for large projects
    $scanDir = $p.dir

    $timings = @()
    for ($i = 1; $i -le $RUNS; $i++) {
        Write-Host "   Run $i/$RUNS..." -ForegroundColor DarkGray -NoNewline

        # Brief pause between runs for consistent baseline
        Start-Sleep -Seconds 2

        $stopwatch = [System.Diagnostics.Stopwatch]::StartNew()

        & $JAVA -jar $JAR -c $CONFIG -f plain $scanDir 2>&1 | Out-Null

        $stopwatch.Stop()
        $ms = $stopwatch.Elapsed.TotalMilliseconds
        $timings += $ms
        Write-Host " $([math]::Round($ms, 0)) ms" -ForegroundColor Green
    }

    $mean = ($timings | Measure-Object -Average).Average
    # 95% CI: t-value for n=3 is 4.303
    $sd   = [math]::Sqrt((($timings | ForEach-Object { ($_ - $mean) * ($_ - $mean) }) | Measure-Object -Sum).Sum / ($RUNS - 1))
    $ci   = 4.303 * ($sd / [math]::Sqrt($RUNS))

    Write-Host "   Mean: $([math]::Round($mean,1)) ms  |  95% CI: ±$([math]::Round($ci,1)) ms" -ForegroundColor Yellow

    $results += [PSCustomObject]@{
        Project   = $p.name
        GitHub    = $p.github
        FileCount = $fileCount
        Run1_ms   = [math]::Round($timings[0], 1)
        Run2_ms   = [math]::Round($timings[1], 1)
        Run3_ms   = [math]::Round($timings[2], 1)
        Mean_ms   = [math]::Round($mean, 1)
        StdDev_ms = [math]::Round($sd, 1)
        CI95_ms   = [math]::Round($ci, 1)
    }
}

# (no temp files to clean)

# ---------------------------------------------------------------------------
# Step 3: Save results
# ---------------------------------------------------------------------------
$csvPath = "$PARTB\partB_results.csv"
$results | Export-Csv -Path $csvPath -NoTypeInformation -Encoding UTF8
Write-Host "`n=== Results saved to: $csvPath ===" -ForegroundColor Green

# Print summary table
Write-Host "`n=== SUMMARY ===" -ForegroundColor Yellow
Write-Host ("| {0,-35} | {1,6} | {2,10} | {3,10} |" -f "Project", "Files", "Mean (ms)", "±CI (ms)")
Write-Host ("| {0,-35} | {1,6} | {2,10} | {3,10} |" -f ("-"*35), ("---"*2), ("---"*3), ("---"*3))
foreach ($r in $results) {
    Write-Host ("| {0,-35} | {1,6} | {2,10} | {3,10} |" -f $r.Project, $r.FileCount, $r.Mean_ms, $r.CI95_ms)
}

Write-Host "`nDone. Run generate_graph.py next." -ForegroundColor Cyan
