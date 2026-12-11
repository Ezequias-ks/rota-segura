import Foundation
import CoreLocation
import RotaSeguraCore

/// Gerenciador de cercas virtuais (Geofencing) para alertas preventivos de proximidade.
public final class GerenciadorCercasRisco: NSObject, ObservableObject, CLLocationManagerDelegate {

    @Published public private(set) var autorizacao: CLAuthorizationStatus = .notDetermined
    @Published public private(set) var monitoramentoAtivo: Bool = false

    private let manager = CLLocationManager()

    public override init() {
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyBestForNavigation
        autorizacao = manager.authorizationStatus
    }

    public func solicitarPermissao() {
        manager.requestAlwaysAuthorization()
    }

    public func atualizarCercas(zonas: [ZonaRisco]) {
        for regiao in manager.monitoredRegions {
            manager.stopMonitoring(for: regiao)
        }

        let comCoordenadas = zonas.filter { $0.ativo && !$0.excluida && $0.latitude != nil && $0.longitude != nil }.prefix(20)
        for zona in comCoordenadas {
            guard let lat = zona.latitude, let lon = zona.longitude else { continue }
            let centro = CLLocationCoordinate2D(latitude: lat, longitude: lon)
            let raio = min(max(zona.raioMetros ?? 350.0, 100.0), manager.maximumRegionMonitoringDistance)
            let regiao = CLCircularRegion(center: centro, radius: raio, identifier: zona.uuidZonaLocal)
            regiao.notifyOnEntry = true
            regiao.notifyOnExit = false
            manager.startMonitoring(for: regiao)
        }
        monitoramentoAtivo = !comCoordenadas.isEmpty
    }

    public func pararTudo() {
        for regiao in manager.monitoredRegions {
            manager.stopMonitoring(for: regiao)
        }
        monitoramentoAtivo = false
    }

    public func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        autorizacao = manager.authorizationStatus
    }

    public func locationManager(_ manager: CLLocationManager, didEnterRegion region: CLRegion) {
        NotificadorRisco.dispararAlertaCerca(identificador: region.identifier)
    }
}
