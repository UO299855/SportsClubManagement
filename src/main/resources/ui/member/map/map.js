/**
 * Notificador de eventos de JavaScript hacia la interfaz Swing en Java.
 */
class JavaBridgeNotifier {
    static notifyRepaint() {
        if (window.javaBridge && typeof window.javaBridge.requestRepaint === 'function') {
            window.javaBridge.requestRepaint();
        }
    }

    static notifyFacilityClick(facilityId) {
        if (window.javaBridge && typeof window.javaBridge.onFacilityClick === 'function') {
            window.javaBridge.onFacilityClick(facilityId);
        }
    }
}

/**
 * Corrector de parpadeos/bloqueos de renderizado específicos del WebKit de JavaFX.
 */
class WebKitRenderFixer {
    constructor(map) {
        this.map = map;
        this.isFixingRender = false;
        this.scrollTimeout = null;
    }

    forceRefresh() {
        if (this.isFixingRender) return;
        this.isFixingRender = true;

        this.map.invalidateSize({ animate: false });

        // Simular un micro-drag de 1px para forzar el repintado en Prism/WebKit
        requestAnimationFrame(() => {
            this.map.panBy([1, 0], { animate: false });
            requestAnimationFrame(() => {
                this.map.panBy([-1, 0], { animate: false });
                this.isFixingRender = false;
            });
        });
    }

    scheduleDebouncedRefresh(delayMs = 100) {
        clearTimeout(this.scrollTimeout);
        this.scrollTimeout = setTimeout(() => this.forceRefresh(), delayMs);
    }
}

/**
 * Gestor principal del mapa Leaflet.
 */
class FacilityMapManager {
    constructor(containerId, initialCoords = [43.3619, -5.8494], initialZoom = 13) {
        this.containerId = containerId;
        this.initialCoords = initialCoords;
        this.initialZoom = initialZoom;

        this.map = null;
        this.renderFixer = null;
        this.layerInstalaciones = null;

        this.init();
    }

    init() {
        this.createMap();
        this.setupTileLayer();
        this.renderFixer = new WebKitRenderFixer(this.map);
        this.bindEvents();
    }

    createMap() {
        this.map = L.map(this.containerId, {
            zoomAnimation: true,
            fadeAnimation: true,
            markerZoomAnimation: false,
            zoomSnap: 1,
            wheelDebounceTime: 200,
            preferCanvas: true
        }).setView(this.initialCoords, this.initialZoom);
    }

    setupTileLayer() {
        L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            updateWhenIdle: true,
            updateWhenZooming: false,
            keepBuffer: 2,
            attribution: '&copy; <a href="http://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        }).addTo(this.map);
    }

    bindEvents() {
        window.addEventListener('resize', () => this.map.invalidateSize());

        this.map.on('zoomend', () => {
            this.renderFixer.forceRefresh();
            JavaBridgeNotifier.notifyRepaint();
        });

        this.map.on('zoomlevelschange moveend', () => {
            this.renderFixer.scheduleDebouncedRefresh(100);
            JavaBridgeNotifier.notifyRepaint();
        });
    }

    addInitialMarker() {
        L.marker(this.initialCoords)
            .addTo(this.map)
            .bindPopup('¡Hola desde Swing y Leaflet!')
            .openPopup();
    }

    loadFacilitiesGeoJSON(geoJsonData) {
        if (this.layerInstalaciones) {
            this.map.removeLayer(this.layerInstalaciones);
        }

        this.layerInstalaciones = L.geoJSON(geoJsonData, {
            style: (feature) => this.getPolygonStyle(feature),
            onEachFeature: (feature, layer) => this.setupFeatureInteractions(feature, layer)
        }).addTo(this.map);

        if (this.layerInstalaciones.getBounds().isValid()) {
            this.map.fitBounds(this.layerInstalaciones.getBounds());
        }
    }

    getPolygonStyle(feature) {
        return {
            color: feature.properties.strokeColor || '#2b5c8f',
            weight: 2,
            opacity: 0.8,
            fillColor: feature.properties.fillColor || '#3498db',
            fillOpacity: 0.4
        };
    }

    setupFeatureInteractions(feature, layer) {
        if (feature.properties && feature.properties.nombre) {
            layer.bindTooltip(feature.properties.nombre, {
                permanent: false,
                direction: 'center',
                className: 'custom-tooltip'
            });
        }

        layer.on({
            mouseover: (e) => {
                const poly = e.target;
                poly.setStyle({
                    fillOpacity: 0.7,
                    weight: 3,
                    fillColor: '#e74c3c'
                });
                poly.bringToFront();
            },
            mouseout: (e) => {
                if (this.layerInstalaciones) {
                    this.layerInstalaciones.resetStyle(e.target);
                }
            },
            click: () => {
                if (feature.properties && feature.properties.id) {
                    JavaBridgeNotifier.notifyFacilityClick(feature.properties.id);
                }
            }
        });
    }
}

// Inicialización global al cargar la página
let mapManager;
document.addEventListener('DOMContentLoaded', () => {
    mapManager = new FacilityMapManager('map');
    mapManager.addInitialMarker();
});

// Función expuesta globalmente para recibir invocaciones desde Java (executeScript)
function cargarInstalaciones(geoJsonData) {
    if (mapManager) {
        mapManager.loadFacilitiesGeoJSON(geoJsonData);
    }
}