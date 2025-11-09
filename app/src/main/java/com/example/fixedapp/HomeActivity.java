package com.example.fixedapp;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View; // Importe o View
import android.widget.Toast;

import com.example.fixedapp.chat.ChatListActivity;
import com.example.fixedapp.chat.ChatRoom;
import com.example.fixedapp.profile.ProfileActivity;
import com.example.fixedapp.service.CreateServiceActivity;
import com.example.fixedapp.service.ServiceListActivity;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton; // Importe o FAB
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import com.google.maps.DirectionsApi;
import com.google.maps.GeoApiContext;
import com.google.maps.android.PolyUtil;
import com.google.maps.model.DirectionsResult;
import com.google.maps.model.TravelMode;
import com.google.maps.errors.ZeroResultsException;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private BottomNavigationView bottomNavigationView;
    private FusedLocationProviderClient fusedLocationClient;

    // --- NOVO BOTÃO ---
    private FloatingActionButton clearRouteButton;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private ListenerRegistration chatListener;
    private String currentUserId;
    private String googleApiKey;

    private Polyline currentRoutePolyline;
    private LatLng pendingRouteDestination = null;

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;
    private static final String TAG = "HomeActivity_GPS";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        googleApiKey = getString(R.string.google_maps_api_key);

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
        } else {
            goToLogin();
            return;
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        bottomNavigationView = findViewById(R.id.bottomNavigation);
        setupBottomNavigation();

        // --- ENCONTRA E CONFIGURA O NOVO BOTÃO ---
        clearRouteButton = findViewById(R.id.clearRouteButton);
        setupClearButtonListener();
        // --- FIM DA CONFIGURAÇÃO DO NOVO BOTÃO ---

        listenForUnreadMessages();

        handleIntent(getIntent());
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_services) {
                Intent intent = new Intent(HomeActivity.this, CreateServiceActivity.class);
                startActivity(intent);
                return true;
            } else if (itemId == R.id.nav_my_services) {
                Intent intent = new Intent(HomeActivity.this, ServiceListActivity.class);
                startActivity(intent);
                return true;
            } else if (itemId == R.id.nav_chat) {
                Intent intent = new Intent(HomeActivity.this, ChatListActivity.class);
                startActivity(intent);
                return true;
            } else if (itemId == R.id.nav_profile) {
                Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
                startActivity(intent);
                return true;
            }
            return false;
        });
    }

    // --- NOVA FUNÇÃO PARA O BOTÃO LIMPAR ---
    private void setupClearButtonListener() {
        clearRouteButton.setOnClickListener(v -> {
            Log.d(TAG, "Botão 'Limpar Rota' clicado.");
            clearMapRoute(); // Limpa a rota e os pinos
            zoomToCurrentLocation(); // Volta o zoom para o usuário
        });
    }

    // --- LÓGICA DE LOCALIZAÇÃO E MAPA ---

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        Log.d(TAG, "onMapReady: Mapa está pronto.");

        mMap.getUiSettings().setMyLocationButtonEnabled(true); // Liga o botão "alvo"

        checarPermissaoDeLocalizacao(); // Inicia o fluxo
    }

    private void checarPermissaoDeLocalizacao() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Permissão já concedida. Ativando localização.");
            ativarMinhaLocalizacao();
        } else {
            Log.d(TAG, "Solicitando permissão de localização.");
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Permissão concedida agora. Ativando localização.");
                ativarMinhaLocalizacao();
            } else {
                Toast.makeText(this, "Permissão de localização negada.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        Log.d(TAG, "onNewIntent: Recebeu novo Intent.");
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent != null && intent.hasExtra("TARGET_LATITUDE")) {
            Log.d(TAG, "handleIntent: Recebeu coordenadas do chat.");
            double lat = intent.getDoubleExtra("TARGET_LATITUDE", 0);
            double lng = intent.getDoubleExtra("TARGET_LONGITUDE", 0);
            pendingRouteDestination = new LatLng(lat, lng);

            intent.removeExtra("TARGET_LATITUDE");

            if (mMap != null) {
                processLocationLogic();
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void ativarMinhaLocalizacao() {
        if (mMap == null) return;

        mMap.setMyLocationEnabled(true);
        Log.d(TAG, "ativarMinhaLocalizacao: Ponto azul ativado.");

        // --- LÓGICA DE LIMPEZA FOI REMOVIDA DAQUI ---
        // O botão "Meu Local" (alvo) agora só faz sua função padrão:
        // centralizar no usuário.

        processLocationLogic();
    }

    /**
     * Ponto central de decisão: Dar zoom ou desenhar a rota?
     */
    private void processLocationLogic() {
        if (mMap == null) {
            Log.d(TAG, "processLocationLogic: Mapa não está pronto, saindo.");
            return;
        }

        if (pendingRouteDestination != null) {
            Log.d(TAG, "processLocationLogic: Destino pendente encontrado, desenhando rota.");
            drawRouteToDestination();
        } else {
            Log.d(TAG, "processLocationLogic: Sem destino pendente, dando zoom no usuário.");
            zoomToCurrentLocation();
        }
    }

    /**
     * (ZOOM INICIAL CORRIGIDO)
     * Pega a localização ATUAL e dá zoom nela.
     */
    @SuppressLint("MissingPermission")
    private void zoomToCurrentLocation() {
        if (mMap == null) return;

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        Log.d(TAG, "zoomToCurrentLocation: Localização encontrada, dando zoom.");
                        LatLng localizacaoAtual = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(localizacaoAtual, 15f));
                    } else {
                        Log.w(TAG, "zoomToCurrentLocation: Falha ao obter localização (retornou null).");
                    }
                })
                .addOnFailureListener(this, e -> {
                    Log.e(TAG, "Falha no listener do zoomToCurrentLocation", e);
                });
    }

    /**
     * Pega a localização ATUAL (Origem) e desenha a rota até o Destino.
     */
    @SuppressLint("MissingPermission")
    private void drawRouteToDestination() {
        if (mMap == null) return;

        final LatLng destination = pendingRouteDestination;
        pendingRouteDestination = null; // Limpa o destino pendente

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        LatLng origin = new LatLng(location.getLatitude(), location.getLongitude());

                        clearMapRoute(); // Limpa o mapa antes de desenhar a nova rota
                        mMap.addMarker(new MarkerOptions().position(origin).title("Sua Localização"));
                        mMap.addMarker(new MarkerOptions().position(destination).title("Destino"));

                        ExecutorService executor = Executors.newSingleThreadExecutor();
                        executor.submit(() -> {
                            try {
                                GeoApiContext context = new GeoApiContext.Builder()
                                        .apiKey(googleApiKey)
                                        .build();

                                Log.d(TAG, "Buscando rota de " + origin + " para " + destination);

                                DirectionsResult result = DirectionsApi.newRequest(context)
                                        .origin(new com.google.maps.model.LatLng(origin.latitude, origin.longitude))
                                        .destination(new com.google.maps.model.LatLng(destination.latitude, destination.longitude))
                                        .mode(TravelMode.DRIVING)
                                        .await();

                                String encodedPolyline = result.routes[0].overviewPolyline.getEncodedPath();
                                List<LatLng> decodedPath = PolyUtil.decode(encodedPolyline);

                                runOnUiThread(() -> {
                                    if (currentRoutePolyline != null) {
                                        currentRoutePolyline.remove();
                                    }
                                    currentRoutePolyline = mMap.addPolyline(new PolylineOptions()
                                            .addAll(decodedPath)
                                            .color(Color.BLUE)
                                            .width(12));

                                    LatLngBounds bounds = new LatLngBounds.Builder()
                                            .include(origin)
                                            .include(destination)
                                            .build();
                                    mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 150));
                                    Log.d(TAG, "Rota desenhada com sucesso.");

                                    // --- MOSTRA O BOTÃO DE LIMPAR ---
                                    clearRouteButton.setVisibility(View.VISIBLE);
                                });

                            } catch (ZeroResultsException e) {
                                Log.w(TAG, "Nenhuma rota encontrada (ZeroResultsException).", e);
                                runOnUiThread(() -> {
                                    Toast.makeText(this, "Nenhuma rota terrestre encontrada.", Toast.LENGTH_SHORT).show();
                                    LatLngBounds bounds = new LatLngBounds.Builder()
                                            .include(origin)
                                            .include(destination)
                                            .build();
                                    mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 150));

                                    // --- MOSTRA O BOTÃO DE LIMPAR (mesmo se falhar) ---
                                    clearRouteButton.setVisibility(View.VISIBLE);
                                });
                            } catch (Exception e) {
                                Log.e(TAG, "Erro genérico ao buscar rota", e);
                                runOnUiThread(() -> Toast.makeText(this, "Erro ao calcular rota.", Toast.LENGTH_SHORT).show());
                            }
                        });

                    } else {
                        Log.w(TAG, "drawRouteToDestination: Falha ao obter localização de ORIGEM (retornou null).");
                    }
                });
    }

    /**
     * --- FUNÇÃO DE LIMPEZA ---
     * Remove a linha da rota (Polyline) e todos os marcadores do mapa.
     * E ESCONDE o botão de limpar.
     */
    private void clearMapRoute() {
        if (mMap == null) return;
        if (currentRoutePolyline != null) {
            currentRoutePolyline.remove();
            currentRoutePolyline = null;
        }
        mMap.clear(); // Limpa TODOS os marcadores (os "blips")

        if (clearRouteButton != null) {
            clearRouteButton.setVisibility(View.GONE); // Esconde o botão
        }
        Log.d(TAG, "clearMapRoute: Rota e marcadores limpos.");
    }

    // --- MÉTODOS DO BADGE (Sem mudanças) ---
    private void listenForUnreadMessages() {
        if (currentUserId == null) return;
        Query query = db.collection("chat_rooms")
                .whereArrayContains("participantIds", currentUserId);

        chatListener = query.addSnapshotListener((value, error) -> {
            if (error != null) { Log.w("HOME_CHAT", "Listen failed.", error); return; }
            long totalUnreadCount = 0;
            if (value != null) {
                for (QueryDocumentSnapshot doc : value) {
                    ChatRoom room = doc.toObject(ChatRoom.class);
                    if (room.getUnreadCounts() != null && room.getUnreadCounts().containsKey(currentUserId)) {
                        totalUnreadCount += room.getUnreadCounts().get(currentUserId);
                    }
                }
            }
            updateChatBadge(totalUnreadCount);
        });
    }

    private void updateChatBadge(long count) {
        BadgeDrawable badge = bottomNavigationView.getOrCreateBadge(R.id.nav_chat);
        if (count > 0) {
            badge.setVisible(true);
            badge.setNumber((int) count);
        } else {
            badge.setVisible(false);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (chatListener != null) {
            chatListener.remove();
        }
    }

    private void goToLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}