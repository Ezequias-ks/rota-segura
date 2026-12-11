import Foundation
import Vision
#if canImport(UIKit)
import UIKit
#endif

/// Leitor OCR local via Apple Vision (100% on-device, compatível com LGPD).
public enum LeitorTelaVision {

    #if canImport(UIKit)
    public static func extrairLinhas(daImagem imagem: UIImage) async throws -> [String] {
        guard let cgImage = imagem.cgImage else { return [] }
        return try await extrairLinhas(cgImage: cgImage)
    }
    #endif

    public static func extrairLinhas(cgImage: CGImage) async throws -> [String] {
        try await withCheckedThrowingContinuation { continuation in
            let request = VNRecognizeTextRequest { req, error in
                if let error {
                    continuation.resume(throwing: error)
                    return
                }
                let observacoes = req.results as? [VNRecognizedTextObservation] ?? []
                let linhas = observacoes.compactMap { $0.topCandidates(1).first?.string }
                continuation.resume(returning: linhas)
            }
            request.recognitionLevel = .accurate
            request.recognitionLanguages = ["pt-BR", "es-ES", "en-US"]
            request.usesLanguageCorrection = true

            let handler = VNImageRequestHandler(cgImage: cgImage, options: [:])
            DispatchQueue.global(qos: .userInitiated).async {
                do {
                    try handler.perform([request])
                } catch {
                    continuation.resume(throwing: error)
                }
            }
        }
    }
}
