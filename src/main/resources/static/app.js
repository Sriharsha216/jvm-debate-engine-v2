"use strict";

const $ = id => document.getElementById(id);

const history = {
    cpu: [],
    heap: []
};

const MAX_POINTS = 40;

const pageTitles = {
    overview: "System Overview",
    debate: "AI Debate Workspace",
    monitor: "JVM Performance Monitor",
    recorder: "Java Flight Recorder",
    benchmark: "Performance Benchmarks",
    settings: "Engine Settings"
};

// SIDEBAR NAVIGATION

function navigate(page) {

    document.querySelectorAll(".page").forEach(section => {
        section.classList.toggle("active", section.id === page);
    });

    document.querySelectorAll(".nav-item").forEach(button => {
        button.classList.toggle(
            "active",
            button.dataset.page === page
        );
    });

    $("pageTitle").textContent = pageTitles[page];

    requestAnimationFrame(renderCharts);
}

document.querySelectorAll(".nav-item").forEach(button => {

    button.addEventListener("click", () => {
        navigate(button.dataset.page);
    });

});

document.querySelectorAll("[data-target]").forEach(button => {

    button.addEventListener("click", () => {
        navigate(button.dataset.target);
    });

});

// BACKEND CONNECTION

async function fetchJson(url) {

    const response = await fetch(url, {
        cache: "no-store",
        signal: AbortSignal.timeout(5000)
    });

    if (!response.ok) {
        throw new Error("HTTP " + response.status);
    }

    return response.json();
}

function setStatus(online) {

    $("serverStatus").textContent =
        online ? "Server Online" : "Server Offline";

    const dot = document.querySelector(".status-dot");

    dot.style.background =
        online ? "#22c55e" : "#ef4444";

    dot.style.boxShadow = online
        ? "0 0 0 5px #dcfce7"
        : "0 0 0 5px #fee2e2";
}

async function checkHealth() {

    try {

        const data = await fetchJson("/api/health");

        $("javaVersion").textContent =
            "Java " + data.javaVersion;

        setStatus(true);

    } catch (error) {

        setStatus(false);
    }
}

// LIVE JVM METRICS

function formatPercent(value) {

    return Number.isFinite(value) && value >= 0
        ? value.toFixed(2) + "%"
        : "Unavailable";
}

function pushHistory(series, value) {

    series.push(
        Number.isFinite(value) && value >= 0
            ? value
            : null
    );

    if (series.length > MAX_POINTS) {
        series.shift();
    }
}

async function updateMetrics() {

    try {

        const data = await fetchJson("/api/metrics");

        setStatus(true);

        $("cpuValue").textContent =
            formatPercent(data.cpu);

        $("heapValue").textContent =
            data.heapUsed.toFixed(2) + " MB";

        $("heapLimit").textContent =
            "Maximum heap " +
            data.maxHeap.toFixed(0) + " MB";

        $("monitorCpu").textContent =
            formatPercent(data.cpu);

        $("monitorHeap").textContent =
            formatPercent(data.heapPercent);

        $("threadCount").textContent = data.threads;

        $("gcCount").textContent = data.gcCount;

        $("gcTime").textContent = data.gcTime + " ms";

        pushHistory(history.cpu, data.cpu);
        pushHistory(history.heap, data.heapPercent);

        renderCharts();

    } catch (error) {

        setStatus(false);

        pushHistory(history.cpu, null);
        pushHistory(history.heap, null);

        renderCharts();

        console.warn("Metrics unavailable:", error.message);
    }
}

// CANVAS SETUP

function prepareCanvas(id) {

    const canvas = $(id);

    if (!canvas || canvas.clientWidth === 0) {
        return null;
    }

    const width = canvas.clientWidth;
    const height = canvas.clientHeight;
    const ratio = window.devicePixelRatio || 1;

    canvas.width = width * ratio;
    canvas.height = height * ratio;

    const ctx = canvas.getContext("2d");

    ctx.scale(ratio, ratio);

    return { ctx, width, height };
}

// TELEMETRY LINE CHART

function drawTelemetry(id) {

    const chart = prepareCanvas(id);

    if (!chart) return;

    const { ctx, width, height } = chart;

    const left = 44;
    const right = 16;
    const top = 20;
    const bottom = 32;

    const plotWidth = width - left - right;
    const plotHeight = height - top - bottom;

    if (plotWidth <= 0 || plotHeight <= 0) return;

    ctx.clearRect(0, 0, width, height);

    ctx.font = "11px Inter, sans-serif";
    ctx.textAlign = "right";

    for (let value = 0; value <= 100; value += 20) {

        const y = top + plotHeight -
            value / 100 * plotHeight;

        ctx.strokeStyle = "#e2e8f0";
        ctx.lineWidth = 1;

        ctx.beginPath();
        ctx.moveTo(left, y);
        ctx.lineTo(width - right, y);
        ctx.stroke();

        ctx.fillStyle = "#64748b";
        ctx.fillText(value + "%", left - 8, y + 4);
    }

    function drawSeries(values, color) {

        ctx.strokeStyle = color;
        ctx.fillStyle = color;
        ctx.lineWidth = 2;
        ctx.lineJoin = "round";
        ctx.lineCap = "round";

        ctx.beginPath();

        let started = false;

        values.forEach((value, index) => {

            if (value === null) {
                started = false;
                return;
            }

            const x = left +
                index / (MAX_POINTS - 1) * plotWidth;

            const y = top + plotHeight -
                Math.min(100, Math.max(0, value)) /
                100 * plotHeight;

            if (!started) {
                ctx.moveTo(x, y);
                started = true;
            } else {
                ctx.lineTo(x, y);
            }

        });

        ctx.stroke();

        values.forEach((value, index) => {

            if (value === null) return;

            const x = left +
                index / (MAX_POINTS - 1) * plotWidth;

            const y = top + plotHeight -
                Math.min(100, Math.max(0, value)) /
                100 * plotHeight;

            ctx.beginPath();
            ctx.arc(x, y, 2, 0, Math.PI * 2);
            ctx.fill();
        });
    }

    drawSeries(history.cpu, "#2563eb");
    drawSeries(history.heap, "#0d9488");

    ctx.fillStyle = "#64748b";
    ctx.textAlign = "center";

    ctx.fillText(
        "Runtime samples",
        left + plotWidth / 2,
        height - 8
    );
}

// BENCHMARK BAR CHART

let latestBenchmarkData = [];

function drawBenchmark() {

    const chart = prepareCanvas("benchmarkChart");

    if (!chart) return;

    const { ctx, width, height } = chart;

    ctx.clearRect(0, 0, width, height);

    if (latestBenchmarkData.length === 0) {

        ctx.font = "13px Inter, sans-serif";
        ctx.textAlign = "center";
        ctx.fillStyle = "#64748b";

        ctx.fillText(
            "Run a benchmark to view measured results.",
            width / 2,
            height / 2
        );

        return;
    }

    const names = {
        SINGLE_AGENT: "Single Agent",
        FIXED_DEBATE: "Fixed Debate",
        ADAPTIVE_DEBATE: "Adaptive Debate"
    };

    const colors = {
        SINGLE_AGENT: "#94a3b8",
        FIXED_DEBATE: "#2563eb",
        ADAPTIVE_DEBATE: "#0d9488"
    };

    const left = 120;
    const right = 85;
    const plotWidth = width - left - right;

    if (plotWidth <= 0) return;

    const max = Math.max(
        ...latestBenchmarkData.map(r => r.latencyMs),
        1
    );

    const rowHeight = height /
        latestBenchmarkData.length;

    latestBenchmarkData.forEach((item, index) => {

        const y = index * rowHeight +
            (rowHeight - 30) / 2;

        ctx.font = "11px Inter, sans-serif";
        ctx.textAlign = "right";
        ctx.fillStyle = "#475569";

        ctx.fillText(
            names[item.strategy],
            left - 10,
            y + 19
        );

        ctx.fillStyle = "#f1f5f9";
        ctx.fillRect(left, y, plotWidth, 30);

        const barWidth =
            item.latencyMs / max * plotWidth;

        ctx.fillStyle = colors[item.strategy];
        ctx.fillRect(left, y, barWidth, 30);

        ctx.textAlign = "left";
        ctx.fillStyle = "#172033";

        ctx.fillText(
            item.latencyMs.toFixed(2) + " ms",
            left + barWidth + 8,
            y + 19
        );
    });
}

// RENDER CHARTS

function renderCharts() {

    drawTelemetry("telemetryChart");
    drawTelemetry("monitorChart");
    drawBenchmark();
}

window.addEventListener("resize", renderCharts);

// AUTOMATIC REFRESH

async function pollMetrics() {

    await updateMetrics();

    setTimeout(pollMetrics, 2000);
}

// INITIALIZE APPLICATION

checkHealth();
pollMetrics();
renderCharts();

console.log("JVM Debate Engine initialized.");

// ==========================================
// INTERACTIVE DEBATE WORKSPACE
// ==========================================

const debateButton = $("startDebate");

debateButton.disabled = false;

debateButton.nextElementSibling;

$("question").maxLength = 4000;

const debateNotice = debateButton.parentElement.nextElementSibling;

if (debateNotice) {
    debateNotice.textContent =
        "Simulation mode: AI responses are simulated. Disagreement is calculated using text-based heuristics.";
}

async function startDebateSession() {

    const question = $("question").value.trim();
    const strategy = $("strategy").value;

    if (!question) {
        alert("Please enter a question.");
        $("question").focus();
        return;
    }

    debateButton.disabled = true;
    debateButton.textContent = "Debate Running...";

    $("generatorOutput").textContent =
        "Executing simulated generator...";

    $("reviewerOutput").textContent =
        "Waiting for review...";

    $("decisionLog").textContent =
        "Adaptive engine is processing the request.";

    $("finalAnswer").textContent =
        "Waiting for execution results...";

    try {

        const response = await fetch("/api/debate", {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                question,
                strategy
            }),

            signal: AbortSignal.timeout(30000)
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(
                data.error || "Debate request failed."
            );
        }

        const rounds = data.rounds;

        $("generatorOutput").textContent =
            rounds.map(round =>
                "ROUND " + round.round +
                "\n" + round.generator
            ).join("\n\n");

        $("reviewerOutput").textContent =
            rounds.map(round =>
                "ROUND " + round.round +
                "\n" + round.reviewer
            ).join("\n\n");

        $("decisionLog").textContent =
            rounds.map(round => {

                const disagreement =
                    round.disagreement >= 0
                    ? (round.disagreement * 100).toFixed(2) + "%"
                    : "Not applicable";

                return [
                    "ROUND " + round.round,
                    "Mode: " + round.mode,
                    "Heuristic disagreement: " + disagreement,
                    "CPU snapshot: " + formatPercent(round.cpu),
                    "Heap utilization: " + formatPercent(round.heapPercent),
                    "Decision: " + round.decision
                ].join("\n");

            }).join("\n\n------------------------\n\n");

        $("finalAnswer").textContent = [

            data.finalAnswer,

            "",
            "EXECUTION REPORT",
            "------------------------",
            "Mode: " + data.mode,
            "Strategy: " + data.strategy,
            "Total rounds: " + data.totalRounds,
            "Operations: " + data.operations,
            "Optimized rounds: " + data.optimizedRounds,
            "Execution latency: " +
                data.latencyMs.toFixed(2) + " ms",
            "Heap change: " +
                data.heapChangeMB.toFixed(2) + " MB",
            "GC events: " + data.gcEvents,
            "GC time: " + data.gcTimeMs + " ms",
            "Real API calls: " + data.realApiCalls

        ].join("\n");

        if (debateNotice) {
            debateNotice.textContent =
                "Simulation completed successfully.";
        }

    } catch (error) {

        $("generatorOutput").textContent =
            "Execution unavailable.";

        $("reviewerOutput").textContent =
            "Review unavailable.";

        $("decisionLog").textContent =
            "ERROR: " + error.message;

        $("finalAnswer").textContent =
            "Debate execution failed. Check the Java server.";

        if (debateNotice) {
            debateNotice.textContent =
                "Request failed: " + error.message;
        }

    } finally {

        debateButton.disabled = false;
        debateButton.textContent = "Start Debate";

    }
}

debateButton.addEventListener(
    "click",
    startDebateSession
);


// ==========================================
// DYNAMIC PERFORMANCE BENCHMARK
// ==========================================

const benchmarkButton = $("runBenchmark");

benchmarkButton.disabled = false;

const benchmarkPanel = $("benchmark");

const benchmarkResults = document.createElement("div");

benchmarkResults.style.marginTop = "24px";

benchmarkButton.parentElement.insertAdjacentElement(
    "afterend",
    benchmarkResults
);

async function runLiveBenchmark() {

    benchmarkButton.disabled = true;
    benchmarkButton.textContent = "Benchmark Running...";

    benchmarkResults.textContent =
        "Executing 180 benchmark runs across 6 questions. Please wait...";

    try {

        const response = await fetch("/api/benchmark", {
            method: "POST",
            signal: AbortSignal.timeout(300000)
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.error || "Benchmark failed.");
        }

        const names = {
            SINGLE_AGENT: "Single Agent",
            FIXED_DEBATE: "Fixed Debate",
            ADAPTIVE_DEBATE: "Adaptive Debate"
        };

        const colors = {
            SINGLE_AGENT: "#94a3b8",
            FIXED_DEBATE: "#2563eb",
            ADAPTIVE_DEBATE: "#0d9488"
        };

        const escapeHtml = value => String(value)
            .replaceAll("&", "&amp;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;")
            .replaceAll('"', "&quot;")
            .replaceAll("'", "&#39;");

        latestBenchmarkData = data.results;

        $("latencyReductionValue").textContent =
            data.latencyReduction.toFixed(2) + "%";

        $("operationReductionValue").textContent =
            data.operationReduction.toFixed(2) + "%";
        drawBenchmark();

        const maxLatency = Math.max(
            ...data.results.map(r => r.latencyMs), 1
        );

        benchmarkResults.innerHTML = `

        <div style="
            background:white;
            border:1px solid #e2e8f0;
            border-radius:18px;
            padding:24px;
            color:#0f172a;
        ">

            <h2>Multi-Question Benchmark Analysis</h2>

            <p style="color:#64748b">
                Scripted simulation workload
            </p>

            <div style="
                display:grid;
                grid-template-columns:repeat(auto-fit,minmax(140px,1fr));
                gap:16px;
                margin:24px 0;
            ">

                ${[
                    ["Questions", data.totalQuestions],
                    ["Measured Executions", data.totalExecutions],
                    ["Strategies", data.results.length],
                    ["Trials per Question", data.trials],
                    ["Latency Reduction",
                        data.latencyReduction.toFixed(2) + "%"],
                    ["Operation Reduction",
                        data.operationReduction.toFixed(2) + "%"]
                ].map(([label, value]) => `

                    <div style="
                        background:#f8fafc;
                        padding:20px;
                        border-radius:12px;
                    ">
                        <small>${label}</small>
                        <h1 style="color:#0f766e">
                            ${escapeHtml(value)}
                        </h1>
                    </div>

                `).join("")}

            </div>

            <h3>Overall Performance Comparison</h3>

            ${data.results.map(r => `

                <div style="margin:20px 0">

                    <div style="
                        display:flex;
                        justify-content:space-between;
                        margin-bottom:8px;
                    ">
                        <strong>${names[r.strategy]}</strong>
                        <span>${r.latencyMs.toFixed(2)} ms</span>
                    </div>

                    <div style="
                        background:#f1f5f9;
                        border-radius:8px;
                        height:24px;
                        overflow:hidden;
                    ">
                        <div style="
                            width:${r.latencyMs / maxLatency * 100}%;
                            height:100%;
                            background:${colors[r.strategy]};
                        "></div>
                    </div>

                </div>

            `).join("")}

            <div style="overflow-x:auto">

                <table style="
                    width:100%;
                    border-collapse:collapse;
                    text-align:left;
                    margin-top:24px;
                ">

                    <thead>
                        <tr>
                            <th>Strategy</th>
                            <th>Rounds</th>
                            <th>Operations</th>
                            <th>Latency</th>
                            <th>Heap Change</th>
                            <th>GC Events</th>
                        </tr>
                    </thead>

                    <tbody>

                        ${data.results.map(r => `
                            <tr>
                                <td>${names[r.strategy]}</td>
                                <td>${r.rounds.toFixed(2)}</td>
                                <td>${r.operations.toFixed(2)}</td>
                                <td>${r.latencyMs.toFixed(2)} ms</td>
                                <td>${r.heapChangeMB.toFixed(2)} MB</td>
                                <td>${r.gcEvents}</td>
                            </tr>
                        `).join("")}

                    </tbody>

                </table>

            </div>

                        <h3 style="margin-top:32px">
                Reference Answer Evaluation
            </h3>

            <p style="color:#64748b;font-size:13px">
                Lexical evaluation of scripted answers.
                Not independent factual accuracy.
            </p>

            <div style="overflow-x:auto">

                <table style="
                    width:100%;
                    border-collapse:collapse;
                    text-align:left;
                    margin-top:20px;
                ">

                    <thead>
                        <tr>
                            <th>Strategy</th>
                            <th>F1 Score</th>
                            <th>Exact Match</th>
                            <th>Contradiction Rate</th>
                            <th>Average Words</th>
                        </tr>
                    </thead>

                    <tbody>

                        ${data.results.map(r => {

                            const percent = value =>
                                Number.isFinite(value)
                                ? (value * 100).toFixed(2) + "%"
                                : "N/A";

                            return `
                                <tr>
                                    <td>
                                        <strong>
                                            ${names[r.strategy]}
                                        </strong>
                                    </td>

                                    <td>
                                        ${percent(r.averageF1)}
                                    </td>

                                    <td>
                                        ${percent(r.exactMatchRate)}
                                    </td>

                                    <td>
                                        ${percent(r.contradictionRate)}
                                    </td>

                                    <td>
                                        ${Number.isFinite(r.averageGeneratedWords)
                                            ? r.averageGeneratedWords.toFixed(1)
                                            : "N/A"}
                                    </td>
                                </tr>
                            `;

                        }).join("")}

                    </tbody>

                </table>

            </div>

            <div style="
                background:#f8fafc;
                padding:18px;
                border-radius:12px;
                margin-top:20px;
                color:#475569;
                font-size:13px;
                line-height:1.7;
            ">
                <strong>Evaluation methodology</strong>

                <p>
                    F1 measures unique-word overlap with
                    reference answers. Exact match measures
                    matching answer text. Contradiction flags
                    are heuristic indicators.
                </p>

                <p>
                    Generated words represent simulated output
                    volume, not actual LLM token consumption.
                </p>

                <p>
                    Reference answers and reviewer responses
                    are scripted, so these scores cannot
                    establish independent AI accuracy.
                </p>

            </div>

<h3 style="margin-top:32px">
                Question-wise Performance
            </h3>

            <div style="overflow-x:auto">

                <table style="
                    width:100%;
                    border-collapse:collapse;
                    text-align:left;
                    margin-top:20px;
                ">

                    <thead>
                        <tr>
                            <th>Category</th>
                            <th>Single</th>
                            <th>Fixed</th>
                            <th>Adaptive</th>
                            <th>Latency Reduction</th>
                            <th>Operation Reduction</th>
                        </tr>
                    </thead>

                    <tbody>

                        ${(data.questionResults || []).map(q => {

                            const single = q.results.find(
                                r => r.strategy === "SINGLE_AGENT"
                            );

                            const fixed = q.results.find(
                                r => r.strategy === "FIXED_DEBATE"
                            );

                            const adaptive = q.results.find(
                                r => r.strategy === "ADAPTIVE_DEBATE"
                            );

                            const reduction = fixed.latencyMs > 0
                                ? (1 - adaptive.latencyMs /
                                    fixed.latencyMs) * 100
                                : null;

                            const operations = fixed.operations > 0
                                ? (1 - adaptive.operations /
                                    fixed.operations) * 100
                                : null;

                            return `
                                <tr>
                                    <td>
                                        <strong>
                                            ${escapeHtml(q.category)}
                                        </strong>
                                        <br>
                                        <small style="color:#64748b">
                                            ${escapeHtml(q.id)}
                                        </small>
                                    </td>

                                    <td>
                                        ${single.latencyMs.toFixed(2)} ms
                                    </td>

                                    <td>
                                        ${fixed.latencyMs.toFixed(2)} ms
                                    </td>

                                    <td>
                                        ${adaptive.latencyMs.toFixed(2)} ms
                                    </td>

                                    <td style="
                                        color:${reduction === null
                                            ? "#64748b"
                                            : reduction >= 0
                                            ? "#0d9488"
                                            : "#dc2626"};
                                        font-weight:600;
                                    ">
                                        ${reduction === null
                                            ? "N/A"
                                            : reduction.toFixed(2) + "%"}
                                    </td>

                                    <td>
                                        ${operations === null
                                            ? "N/A"
                                            : operations.toFixed(2) + "%"}
                                    </td>
                                </tr>
                            `;

                        }).join("")}

                    </tbody>

                </table>

            </div>

            <p style="
                margin-top:24px;
                color:#64748b;
                font-size:13px;
            ">
                Real API calls: ${data.realApiCalls} |
                AI accuracy: ${escapeHtml(data.accuracy)} |
                Workload: Scripted simulation
            </p>

            <p style="color:#64748b;font-size:13px">
                JVM measurements are process-wide.
                These results do not measure live LLM inference.
            </p>

        </div>
        `;

    } catch (error) {

        benchmarkResults.textContent =
            "Benchmark failed: " + error.message;

    } finally {

        benchmarkButton.disabled = false;
        benchmarkButton.textContent = "Run New Benchmark";
    }
}

benchmarkButton.addEventListener(
    "click",
    runLiveBenchmark
);


// ==========================================
// DYNAMIC JAVA FLIGHT RECORDER
// ==========================================

const recordingButton = $("startRecording");

recordingButton.disabled = false;

const recordingResults = document.createElement("div");

recordingResults.style.marginTop = "24px";

recordingButton.parentElement.insertAdjacentElement(
    "afterend",
    recordingResults
);

async function startLiveRecording() {

    recordingButton.disabled = true;
    recordingButton.textContent = "Recording JVM Events...";

    recordingResults.textContent =
        "Java Flight Recorder is capturing runtime events...";

    try {

        const response = await fetch("/api/recording", {

            method: "POST",

            signal: AbortSignal.timeout(60000)

        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(
                data.error || "Recording failed."
            );
        }

        const events = Object.entries(data.events)
            .sort((a, b) => b[1] - a[1]);

        const maxCount = Math.max(
            ...events.map(event => event[1]),
            1
        );

        recordingResults.innerHTML = `
            <div style="
                background:#ffffff;
                border:1px solid #e2e8f0;
                border-radius:18px;
                padding:24px;
                color:#0f172a;
            ">

                <h2>Latest JFR Recording</h2>

                <p style="color:#0d9488">
                    Recording completed successfully
                </p>

                <div style="
                    display:grid;
                    grid-template-columns:repeat(auto-fit,minmax(140px,1fr));
                    gap:16px;
                    margin:24px 0;
                ">

                    <div style="
                        background:#eff6ff;
                        padding:18px;
                        border-radius:12px;
                    ">
                        Total Events
                        <h1>${data.totalEvents}</h1>
                    </div>

                    <div style="
                        background:#f0fdfa;
                        padding:18px;
                        border-radius:12px;
                    ">
                        Event Types
                        <h1>${events.length}</h1>
                    </div>

                    <div style="
                        background:#f8fafc;
                        padding:18px;
                        border-radius:12px;
                    ">
                        File Size
                        <h1>${data.fileSizeKB.toFixed(2)} KB</h1>
                    </div>

                    <div style="
                        background:#f8fafc;
                        padding:18px;
                        border-radius:12px;
                    ">
                        Recording + Save Time
                        <h1>${(data.durationMs / 1000).toFixed(2)} s</h1>
                    </div>

                </div>

                <h3>JVM Event Distribution</h3>

                ${events.map(([name, count]) => `

                    <div style="margin:18px 0">

                        <div style="
                            display:flex;
                            justify-content:space-between;
                            margin-bottom:8px;
                        ">

                            <strong>${name}</strong>
                            <span>${count}</span>

                        </div>

                        <div style="
                            background:#f1f5f9;
                            border-radius:8px;
                            height:20px;
                            overflow:hidden;
                        ">

                            <div style="
                                background:#0d9488;
                                height:100%;
                                width:${count / maxCount * 100}%;
                                border-radius:8px;
                            "></div>

                        </div>

                    </div>

                `).join("")}

                <h3 style="margin-top:30px">
                    Recorded Debate Workload
                </h3>

                <table style="
                    width:100%;
                    text-align:left;
                    margin-top:16px;
                ">

                    <tbody>

                        <tr>
                            <td>Strategy</td>
                            <td>Adaptive Debate</td>
                        </tr>

                        <tr>
                            <td>Total Rounds</td>
                            <td>${data.debate.totalRounds}</td>
                        </tr>

                        <tr>
                            <td>Operations</td>
                            <td>${data.debate.operations}</td>
                        </tr>

                        <tr>
                            <td>Debate Latency</td>
                            <td>${data.debate.latencyMs.toFixed(2)} ms</td>
                        </tr>

                        <tr>
                            <td>Garbage Collection Events</td>
                            <td>${data.debate.gcEvents}</td>
                        </tr>

                    </tbody>

                </table>

                <div style="
                    background:#f8fafc;
                    padding:20px;
                    border-radius:12px;
                    margin-top:24px;
                    overflow-wrap:anywhere;
                ">

                    <strong>Recording File</strong>

                    <p>recordings/${data.filename}</p>

                    <small>
                        Saved locally in the project directory.
                    </small>

                </div>

                <p style="
                    color:#64748b;
                    font-size:13px;
                    margin-top:20px;
                ">
                    Actual JVM events |
                    Simulated AI workload |
                    Java Flight Recorder
                </p>

            </div>
        `;

    } catch (error) {

        recordingResults.textContent =
            "Recording failed: " + error.message;

    } finally {

        recordingButton.disabled = false;
        recordingButton.textContent = "Start Recording";

    }
}

recordingButton.addEventListener(
    "click",
    startLiveRecording
);


// ==========================================
// AI PROVIDER CONFIGURATION STATUS
// ==========================================

const providerPanel = document.createElement("div");

providerPanel.style.marginTop = "24px";

$("settings").appendChild(providerPanel);

async function loadProviderStatus() {

    try {

        const response = await fetch("/api/providers");

        if (!response.ok) {
            throw new Error("Provider status unavailable.");
        }

        const data = await response.json();

        providerPanel.innerHTML = `
            <div style="
                background:white;
                border:1px solid #e2e8f0;
                border-radius:18px;
                padding:24px;
                color:#0f172a;
            ">

                <h2>AI Provider Configuration</h2>

                <p style="color:#64748b">
                    Model providers and execution environment
                </p>

                ${[
                    {
                        name: "Google Gemini",
                        role: "Answer Generator",
                        configured: data.geminiConfigured
                    },
                    {
                        name: "NVIDIA Nemotron / OpenRouter",
                        role: "Independent Reviewer",
                        configured: data.openRouterConfigured
                    }
                ].map(provider => `

                    <div style="
                        display:flex;
                        justify-content:space-between;
                        align-items:center;
                        padding:20px;
                        margin-top:16px;
                        background:#f8fafc;
                        border-radius:12px;
                    ">

                        <div>
                            <strong>${provider.name}</strong>

                            <p style="color:#64748b">
                                ${provider.role}
                            </p>
                        </div>

                        <span style="
                            color:${provider.configured
                                ? "#0d9488" : "#b45309"};
                            font-weight:600;
                        ">
                            ${provider.configured
                                ? "Configured"
                                : "Not Configured"}
                        </span>

                    </div>

                `).join("")}

                <div style="
                    background:#eff6ff;
                    border-radius:12px;
                    padding:20px;
                    margin-top:24px;
                ">

                    <strong>Active Execution Mode</strong>

                    <h2 style="color:#2563eb">
                        SIMULATION
                    </h2>

                    <p>
                        External AI requests are disabled.
                        JVM telemetry remains active.
                    </p>

                </div>

                <p style="
                    color:#64748b;
                    font-size:13px;
                    margin-top:20px;
                ">
                    Configuration detection does not verify
                    provider connectivity or model availability.
                    API credentials are never displayed.
                </p>

            </div>
        `;

    } catch (error) {

        providerPanel.textContent =
            "Provider status unavailable: " + error.message;
    }
}

loadProviderStatus();
