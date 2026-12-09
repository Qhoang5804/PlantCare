// PlantCare sensor - BLE "Hello World" test
// Board: any ESP32 with Bluetooth LE (ESP32, S3, C3). The ESP32-S2 has no Bluetooth.
// The BLE library is included with the ESP32 board package, so nothing extra to install.

#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>

// These two UUIDs must match the ones in BleSensorClient.kt on the Android side.
#define SERVICE_UUID        "7d1c0001-3a4b-4c5d-9e6f-1a2b3c4d5e6f"
#define CHARACTERISTIC_UUID "7d1c0002-3a4b-4c5d-9e6f-1a2b3c4d5e6f"

BLECharacteristic *pCharacteristic = nullptr;
bool deviceConnected = false;
unsigned long counter = 1;

// Reacts to a tablet connecting or disconnecting.
class ServerCallbacks : public BLEServerCallbacks {
  // Called when the tablet connects: start sending messages.
  void onConnect(BLEServer *server) override {
    deviceConnected = true;
    Serial.println("Tablet connected");
  }
  // Called when the tablet disconnects: stop sending and become visible again for the next connection.
  void onDisconnect(BLEServer *server) override {
    deviceConnected = false;
    Serial.println("Tablet disconnected, advertising again");
    BLEDevice::startAdvertising();   // let the tablet find us again
  }
};

// Runs once at power-on: starts Bluetooth, creates the service and characteristic the app looks for, and begins advertising.
void setup() {
  Serial.begin(115200);

  BLEDevice::init("PlantCare-Sensor");
  BLEServer *server = BLEDevice::createServer();
  server->setCallbacks(new ServerCallbacks());

  BLEService *service = server->createService(SERVICE_UUID);
  pCharacteristic = service->createCharacteristic(
    CHARACTERISTIC_UUID,
    BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_NOTIFY
  );
  pCharacteristic->addDescriptor(new BLE2902());   // lets the tablet subscribe to updates
  pCharacteristic->setValue("Hello World");
  service->start();

  BLEAdvertising *advertising = BLEDevice::getAdvertising();
  advertising->addServiceUUID(SERVICE_UUID);
  advertising->setScanResponse(true);
  BLEDevice::startAdvertising();

  Serial.println("Advertising as PlantCare-Sensor");
}

// Runs forever: once a second, if a tablet is connected, sends the next 'Hello World #n' message.
void loop() {
  if (deviceConnected) {
    String message = "Hello World #" + String(counter++);
    pCharacteristic->setValue((uint8_t *)message.c_str(), message.length());
    pCharacteristic->notify();
    Serial.println("Sent: " + message);
  }
  delay(1000);
}
