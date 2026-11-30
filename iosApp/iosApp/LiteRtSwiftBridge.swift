import Foundation
import SharedAssistant
import LiteRTLM

final class LiteRtSwiftBridge: IosLiteRtNativeBridge {
    private var engine: Engine?
    private var conversation: Conversation?
    private let queue = DispatchQueue(label: "com.app.assistant.litert.serial")

    func initialize(modelPath: String, useGpu: Bool, onComplete: @escaping (String?) -> Void) {
        queue.async { [weak self] in
            self?.releaseSync()
            do {
                let backend: Backend = useGpu ? .gpu : .cpu
                let config = EngineConfig(modelPath: modelPath, backend: backend, maxNumTokens: 2048)
                let newEngine = try Engine(config: config)
                try newEngine.initialize()
                self?.engine = newEngine
                self?.conversation = try newEngine.createConversation()
                onComplete(nil)
            } catch {
                onComplete(error.localizedDescription)
            }
        }
    }

    func generateStream(
        prompt: String,
        onToken: @escaping (String) -> Void,
        onDone: @escaping () -> Void,
        onError: @escaping (String) -> Void
    ) {
        queue.async { [weak self] in
            guard let conv = self?.conversation else {
                onError("LiteRT-LM no inicializado en iOS")
                return
            }
            Task {
                do {
                    for try await chunk in conv.sendMessageStream(prompt) {
                        onToken(chunk.text)
                    }
                    onDone()
                } catch {
                    onError(error.localizedDescription)
                }
            }
        }
    }

    func cancel() {
        queue.async { [weak self] in self?.conversation?.cancel() }
    }

    func release() {
        queue.async { [weak self] in self?.releaseSync() }
    }

    private func releaseSync() {
        conversation = nil
        engine = nil
    }
}
