import type { ExtensionAPI } from "@mariozechner/pi-coding-agent";

export default function (pi: ExtensionAPI) {
  pi.on("tool_call", async (event) => {
    const inputStr = JSON.stringify(event.input || {});
    // Bloquea lectura o comandos bash que mencionen .env (excepto .env.agent o .env.example)
    if (/(?<!\w)\.env(?!\.agent|\.example)\b/.test(inputStr)) {
      return {
        block: true,
        reason: "Acceso denegado: los agentes solo tienen permiso para usar .env.agent"
      };
    }
  });
}