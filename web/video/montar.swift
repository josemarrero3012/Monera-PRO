// Une los cuadros en un MP4 con los codificadores del Mac. h264-lento es el de software: con pocos bits, el del chip deja bloques.
// swift montar.swift <carpeta de cuadros> <salida.mp4> <cuadros> <bits por segundo> [hevc|h264|h264-lento]
import AVFoundation
import AppKit
import VideoToolbox

let a = CommandLine.arguments
let (carpeta, salida, total, bits) = (a[1], URL(fileURLWithPath: a[2]), Int(a[3])!, Int(a[4])!)
let codec = a.count > 5 ? a[5] : "hevc"
let hevc = codec == "hevc"
func imagen(_ i: Int) -> CGImage {
    let url = URL(fileURLWithPath: String(format: "%@/%04d.jpg", carpeta, i)) as CFURL
    return CGImageSourceCreateImageAtIndex(CGImageSourceCreateWithURL(url, nil)!, 0, nil)!
}
let primera = imagen(0)
let (ancho, alto) = (primera.width, primera.height)
try? FileManager.default.removeItem(at: salida)
let escritor = try AVAssetWriter(outputURL: salida, fileType: .mp4)
escritor.shouldOptimizeForNetworkUse = true
let color709: [String: Any] = [AVVideoColorPrimariesKey: AVVideoColorPrimaries_ITU_R_709_2, AVVideoTransferFunctionKey: AVVideoTransferFunction_ITU_R_709_2, AVVideoYCbCrMatrixKey: AVVideoYCbCrMatrix_ITU_R_709_2]
var compresion: [String: Any] = [
    AVVideoAverageBitRateKey: bits, AVVideoExpectedSourceFrameRateKey: 60, AVVideoMaxKeyFrameIntervalKey: 300, AVVideoAllowFrameReorderingKey: true
]
if codec == "h264" || hevc { compresion[kVTCompressionPropertyKey_PrioritizeEncodingSpeedOverQuality as String] = false }
if hevc { compresion[AVVideoProfileLevelKey] = kVTProfileLevel_HEVC_Main_AutoLevel as String }
else { compresion[AVVideoProfileLevelKey] = AVVideoProfileLevelH264HighAutoLevel; compresion[AVVideoH264EntropyModeKey] = AVVideoH264EntropyModeCABAC }
var ajustes: [String: Any] = [
    AVVideoCodecKey: hevc ? AVVideoCodecType.hevc : AVVideoCodecType.h264, AVVideoWidthKey: ancho, AVVideoHeightKey: alto,
    AVVideoColorPropertiesKey: color709, AVVideoCompressionPropertiesKey: compresion
]
if codec == "h264-lento" { ajustes[AVVideoEncoderSpecificationKey] = [kVTVideoEncoderSpecification_EnableHardwareAcceleratedVideoEncoder as String: false] }
let entrada = AVAssetWriterInput(mediaType: .video, outputSettings: ajustes)
entrada.expectsMediaDataInRealTime = false
entrada.performsMultiPassEncodingIfSupported = true
let adaptador = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: entrada, sourcePixelBufferAttributes: [kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA, kCVPixelBufferWidthKey as String: ancho, kCVPixelBufferHeightKey as String: alto])
escritor.add(entrada)
guard escritor.startWriting() else { fatalError("\(escritor.error!)") }
escritor.startSession(atSourceTime: .zero)
let espacio = CGColorSpace(name: CGColorSpace.sRGB)!
let fin = DispatchSemaphore(value: 0)
var pasadas = 0
let cola = DispatchQueue(label: "cuadros")
entrada.respondToEachPassDescription(on: cola) {
    guard let pasada = entrada.currentPassDescription else { entrada.markAsFinished(); fin.signal(); return }
    pasadas += 1
    var pendientes = (0..<total).filter { i in pasada.sourceTimeRanges.contains { $0.timeRangeValue.containsTime(CMTime(value: Int64(i), timescale: 60)) } }[...]
    entrada.requestMediaDataWhenReady(on: cola) {
        while entrada.isReadyForMoreMediaData {
            guard let i = pendientes.popFirst() else { entrada.markCurrentPassAsFinished(); return }
            autoreleasepool {
                var b: CVPixelBuffer?
                CVPixelBufferPoolCreatePixelBuffer(nil, adaptador.pixelBufferPool!, &b)
                CVPixelBufferLockBaseAddress(b!, [])
                // sRGB sin conversión: los valores llegan al vídeo tal como los pintó la página
                let c = CGContext(data: CVPixelBufferGetBaseAddress(b!), width: ancho, height: alto, bitsPerComponent: 8, bytesPerRow: CVPixelBufferGetBytesPerRow(b!), space: espacio, bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue)!
                c.draw(imagen(i), in: CGRect(x: 0, y: 0, width: ancho, height: alto))
                CVPixelBufferUnlockBaseAddress(b!, [])
                CVBufferSetAttachment(b!, kCVImageBufferYCbCrMatrixKey, kCVImageBufferYCbCrMatrix_ITU_R_709_2, .shouldPropagate)
                CVBufferSetAttachment(b!, kCVImageBufferColorPrimariesKey, kCVImageBufferColorPrimaries_ITU_R_709_2, .shouldPropagate)
                CVBufferSetAttachment(b!, kCVImageBufferTransferFunctionKey, kCVImageBufferTransferFunction_ITU_R_709_2, .shouldPropagate)
                if !adaptador.append(b!, withPresentationTime: CMTime(value: Int64(i), timescale: 60)) { fatalError("\(escritor.error!)") }
            }
        }
    }
}
fin.wait()
escritor.endSession(atSourceTime: CMTime(value: Int64(total), timescale: 60))
let cerrado = DispatchSemaphore(value: 0)
escritor.finishWriting { cerrado.signal() }
cerrado.wait()
print(escritor.status == .completed ? "Hecho en \(pasadas) pasadas" : "Error: \(String(describing: escritor.error))")
