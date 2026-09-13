// -= Variables =-
const recordButton = document.getElementById("recordButton");
const statusText = document.getElementById("statusText");
const errorText = document.getElementById("errorText");
const transcriptText = document.getElementById("transcriptText");

const CHUNK_TIMESLICE_MS = 1000; // periodic on data available -> chunked capture
const UPLOAD_FIELD_NAME = "audio"; // must match @RequestParam("audio") server-side

let mediaRecorder = null;
let audioChunks = [];

// -= Functions =-
// idle -> recording -> processing -> idle (or -> error, then back to idle)
function setState(state, message) {
    recordButton.disabled = false;
    errorText.hidden = true;

    switch (state) {
        case "idle":
            recordButton.textContent = "Start Recording";
            recordButton.classList.remove("recording");
            statusText.textContent = message ?? "Ready to record.";
            break;
        case "recording":
            recordButton.textContent = "Stop Recording";
            recordButton.classList.add("recording");
            statusText.textContent = message ?? "Recording... speak now.";
            break;
        case "processing":
            recordButton.disabled = true;
            recordButton.classList.remove("recording");
            statusText.textContent = message ?? "Transcribing...";
            break;
        case "error":
            recordButton.textContent = "Start Recording";
            recordButton.classList.remove("recording");
            statusText.textContent = "Ready to record.";
            errorText.textContent = message;
            errorText.hidden = false;
            break;
    }
}

// Mic access & compressed (webm/opus) recording w/ periodic chunking
async function startRecording() {
    let stream;
    try {
        stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    } catch (err) {
        setState("error", "Microphone access was denied or unavailable.");
        return;
    }

    audioChunks = [];
    mediaRecorder = new MediaRecorder(stream, { mimeType: "audio/webm;codecs=opus" });

    mediaRecorder.ondataavailable = (event) => {
        if (event.data.size > 0) audioChunks.push(event.data);
    };
    mediaRecorder.onstop = () => {
        stream.getTracks().forEach((track) => track.stop());
        uploadRecording();
    };

    mediaRecorder.start(CHUNK_TIMESLICE_MS);
    setState("recording");
}

function stopRecording() {
    if (mediaRecorder && mediaRecorder.state !== "inactive") {
        mediaRecorder.stop();
    }
}

// Combine chunked blobs into one clip -> upload -> display result, always return to idle
async function uploadRecording() {
    setState("processing");

    const blob = new Blob(audioChunks, { type: "audio/webm" });
    const formData = new FormData();
    formData.append(UPLOAD_FIELD_NAME, blob, "recording.webm");

    try {
        const response = await fetch("/api/v1/speech/transcribe", {
            method: "POST",
            body: formData,
        });

        if (!response.ok) {
            const errorBody = await response.json().catch(() => null);
            setState("error", errorBody?.message ?? `Transcription failed (HTTP ${response.status}).`);
            return;
        }

        const result = await response.json();
        transcriptText.textContent = result.text;
        setState("idle");
    } catch (err) {
        setState("error", "Network error while uploading the recording.");
    }
}

recordButton.addEventListener("click", () => {
    if (mediaRecorder && mediaRecorder.state === "recording") {
        stopRecording();
    } else {
        startRecording();
    }
});
