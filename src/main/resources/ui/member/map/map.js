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

        this.bounds = null;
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

        this.facilities = new Map();
        this.featuresToFacilities = new Map();

        this.map = null;
        this.renderFixer = null;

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

    highlightFacility(facilityname) {
        const layer = this.facilities.get(facilityname);

        if (!layer) return;

        this.map.fitBounds(layer.getBounds());

        layer.bringToFront();
        setTimeout(() => {
            layer.setStyle({
                color: '#e74c3c',
                weight: 7,
                fillOpacity: 0.7
            })
        }, 500);


        // Reset to normal after a bit
        setTimeout(() => {
            layer.eachLayer((subLayer) => {
                if (subLayer.feature) {
                    subLayer.setStyle(this.getPolygonStyle(subLayer.feature));
                }
            });
        }, 950);
    }


    loadFacilities(facilitiesData) {
        //Deletes the graphics
        this.facilities.forEach((layer) => {
            if (this.map && this.map.hasLayer(layer)) {
                this.map.removeLayer(layer);
            }
        });
        this.facilities.clear();
        this.featuresToFacilities.clear();

        const bounds = L.latLngBounds([]);
        for (const [facilityName, geoJsonString] of Object.entries(facilitiesData)) {
            try {
                const geoJson = typeof geoJsonString === 'string'
                    ? JSON.parse(geoJsonString)
                    : geoJsonString;

                const facilityLayer
                 = L.geoJSON(geoJson, {
                    style: (feature) => this.getPolygonStyle(feature),
                    onEachFeature: (feature, featureLayer) => {
                        this.setupFeatureInteractions(feature, featureLayer, facilityName);
                    }
                }).addTo(this.map);

                // Register in the facilityMap
                this.facilities.set(facilityName, facilityLayer);

                if (facilityLayer.getBounds().isValid()) {
                    bounds.extend(facilityLayer.getBounds());
                }
            } catch (error) {
                console.error(`Error cargando el GeoJSON de "${facilityName}":`, error);
            }
        }
        this.bounds = bounds;
        zoomToBounds();
    }

    zoomToBounds() {
        if(this.bounds && this.bounds.isValid()) {
            this.map.fitBounds(this.bounds);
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

    setupFeatureInteractions(feature, featureLayer, facilityName) {
        this.featuresToFacilities.set(featureLayer, facilityName);

        if (feature.properties && feature.properties.name) {
            featureLayer.bindTooltip(feature.properties.name, {
                permanent: false,
                direction: 'center',
                className: 'custom-tooltip'
            });
        }

        featureLayer.on({
            mouseover: (e) => {
                const name = this.featuresToFacilities.get(e.target);
                const facilityGroup = this.facilities.get(name);

                if (facilityGroup) {
                    facilityGroup.setStyle({
                        fillOpacity: 0.7,
                        weight: 3,
                        fillColor: '#e74c3c'
                    });
                    facilityGroup.bringToFront();
                }
            },
            mouseout: (e) => {
                const name = this.featuresToFacilities.get(e.target);
                const facilityGroup = this.facilities.get(name);
                if (facilityGroup) {
                    facilityGroup.resetStyle();
                    facilityGroup.eachLayer((layer) => {
                        if (layer.feature) {
                            layer.setStyle(this.getPolygonStyle(layer.feature));
                        }
                    });
                }
            },
            click: (e) => {
                const alias = this.featuresToFacilities.get(e.target);
                JavaBridgeNotifier.notifyFacilityClick(alias);
            }
        });
    }
}

// Inicialización global al cargar la página
let mapManager;
document.addEventListener('DOMContentLoaded', () => {
    mapManager = new FacilityMapManager('map');
});

// Exposed functions for the bridge
function loadFacilities(data) {
    if (mapManager) {
        mapManager.loadFacilities(data);
    }
}

function highlight(name) {
    if(mapManager) {
        mapManager.highlightFacility(name);
    }
}

function zoomToBounds() {
    if(mapManager) {
        mapManager.zoomToBounds();
    }
}