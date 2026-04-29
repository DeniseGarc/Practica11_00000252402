package mx.edu.itson.practica11

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.tasks.Task
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var txtid: EditText
    private lateinit var txtnom: EditText
    private lateinit var btnbus: Button
    private lateinit var btnmod: Button
    private lateinit var btnreg: Button
    private lateinit var btneli: Button
    private lateinit var lvDatos: ListView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        txtid = findViewById(R.id.txtid)
        txtnom = findViewById(R.id.txtnom)
        btnbus = findViewById(R.id.btnbus)
        btnmod = findViewById(R.id.btnmod)
        btnreg = findViewById(R.id.btnreg)
        btneli = findViewById(R.id.btneli)
        lvDatos = findViewById(R.id.lvDatos)

        botonRegistrar()
        listarLuchadores()
        botonBuscar()
        botonModificar()
        botonEliminar()
    }

    private fun botonRegistrar() {
        btnreg.setOnClickListener {
            if (txtid.text.toString().trim().isEmpty() || txtnom.text.toString().trim().isEmpty()) {
                ocultarTeclado()
                Toast.makeText(this@MainActivity, "Complete Los Campos Faltantes!!", Toast.LENGTH_SHORT).show()
            } else {
                val id = txtid.text.toString().toInt()
                val nom = txtnom.text.toString().trim()

                val db = FirebaseDatabase.getInstance()
                val dbref = db.getReference(Luchador::class.java.simpleName)

                dbref.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val luc = Luchador(id, nom)

                        agregarLuchador(luc).addOnSuccessListener {
                            ocultarTeclado()
                            Toast.makeText(this@MainActivity, "Luchador Agregado Correctamente!!", Toast.LENGTH_SHORT).show()
                            txtid.setText("")
                            txtnom.setText("")
                            txtid.requestFocus()
                        }.addOnFailureListener {
                            ocultarTeclado()
                            Toast.makeText(this@MainActivity, "Error Al Intentar Agregar Luchador!!", Toast.LENGTH_SHORT).show()
                            txtid.setText("")
                            txtnom.setText("")
                            txtid.requestFocus()
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                    }
                })
            }
        }
    }


    private fun agregarLuchador(luc: Luchador): Task<Void> {
        val db = FirebaseDatabase.getInstance()
        val dbref = db.getReference(Luchador::class.java.simpleName)
        return dbref.push().setValue(luc)
    }


    private fun listarLuchadores() {
        val db = FirebaseDatabase.getInstance()
        val dbref = db.getReference(Luchador::class.java.simpleName)

        val lisluc = ArrayList<Luchador>()
        val ada = ArrayAdapter(this@MainActivity, android.R.layout.simple_list_item_1, lisluc)
        lvDatos.adapter = ada

        dbref.addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val luc = snapshot.getValue(Luchador::class.java)
                if (luc != null) {
                    lisluc.add(luc)
                    ada.notifyDataSetChanged()
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                ada.notifyDataSetChanged()
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {
            }

            override fun onCancelled(error: DatabaseError) {
            }
        })

        lvDatos.setOnItemClickListener { _, _, position, _ ->
            ocultarTeclado()
            val luc = lisluc[position]
            txtid.setText(luc.id.toString())
            txtnom.setText(luc.nombre)
        }

        lvDatos.setOnItemLongClickListener { _, _, position, _ ->
            val luc = lisluc[position]
            val aux = luc.id.toString()

            val database = FirebaseDatabase.getInstance()
            val databaseRef = database.getReference(Luchador::class.java.simpleName)

            databaseRef.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var res = false
                    for (x in snapshot.children) {
                        if (x.child("id").value.toString().equals(aux, ignoreCase = true)) {
                            res = true

                            val a = AlertDialog.Builder(this@MainActivity)
                            a.setTitle("Pregunta")
                            a.setMessage("¿Está Seguro(a) De Querer Eliminar El Registro ($aux)?")
                            a.setCancelable(false)

                            a.setNegativeButton("Cancelar") { _, _ -> }

                            a.setPositiveButton("Aceptar") { _, _ ->
                                x.ref.removeValue()
                                listarLuchadores()
                                ocultarTeclado()
                                Toast.makeText(this@MainActivity, "Registro ($aux) Eliminado Correctamente!!", Toast.LENGTH_SHORT).show()
                                txtid.setText("")
                                txtnom.setText("")
                                txtid.requestFocus()
                            }

                            a.show()
                            break
                        }
                    }

                    if (!res) {
                        ocultarTeclado()
                        Toast.makeText(this@MainActivity, "Error. Id ($aux) No Encontrado. Imposible Eliminar!!", Toast.LENGTH_SHORT).show()
                        txtid.setText("")
                        txtnom.setText("")
                        txtid.requestFocus()
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                }
            })

            true
        }

    }


    private fun botonBuscar() {
        btnbus.setOnClickListener {
            if (txtid.text.toString().trim().isEmpty()) {
                ocultarTeclado()
                Toast.makeText(this@MainActivity, "Indique El Id Para Buscar!!", Toast.LENGTH_SHORT).show()
                txtid.setText("")
                txtid.requestFocus()
            } else {
                val id = txtid.text.toString().toInt()
                val aux = id.toString()

                val db = FirebaseDatabase.getInstance()
                val dbref = db.getReference(Luchador::class.java.simpleName)

                dbref.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        var res = false
                        for (x in snapshot.children) {
                            if (x.child("id").value.toString().equals(aux, ignoreCase = true)) {
                                res = true
                                txtnom.setText(x.child("nombre").value.toString())
                                break
                            }
                        }

                        if (!res) {
                            ocultarTeclado()
                            Toast.makeText(this@MainActivity, "Error. Id ($aux) No Encontrado!!", Toast.LENGTH_SHORT).show()
                            txtid.setText("")
                            txtnom.setText("")
                            txtid.requestFocus()
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                    }
                })
            }
        }
    }


    private fun botonModificar() {
        btnmod.setOnClickListener {
            if (txtid.text.toString().trim().isEmpty() || txtnom.text.toString().trim().isEmpty()) {
                ocultarTeclado()
                Toast.makeText(this@MainActivity, "Complete Los Campos Para Continuar!!!!", Toast.LENGTH_SHORT).show()
                txtid.setText("")
                txtnom.setText("")
                txtid.requestFocus()
            } else {
                val id = txtid.text.toString().toInt()
                val nom = txtnom.text.toString()
                val aux = id.toString()

                val db = FirebaseDatabase.getInstance()
                val dbref = db.getReference(Luchador::class.java.simpleName)

                dbref.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        var res = false
                        var res2 = false
                        for (x in snapshot.children) {
                            if (x.child("id").value.toString().equals(aux, ignoreCase = true)) {
                                res = true
                            }

                            if (x.child("nombre").value.toString().equals(nom, ignoreCase = true)) {
                                res2 = true
                            }

                            // Si el ID existe y si el nombre es nuevo (NO existe), se procede a modificar.
                            if (res && !res2) {
                                val a = AlertDialog.Builder(this@MainActivity)
                                a.setTitle("Pregunta")
                                a.setMessage("¿Está Seguro(a) De Querer Modificar El Nombre Del Registro ($aux)?")
                                a.setCancelable(false)

                                a.setNegativeButton("Cancelar") { _, _ -> }

                                a.setPositiveButton("Aceptar") { _, _ ->
                                    x.ref.child("nombre").setValue(nom)
                                    listarLuchadores()
                                    ocultarTeclado()
                                    Toast.makeText(this@MainActivity, "Dato Modificado Correctamente!!", Toast.LENGTH_SHORT).show()
                                    txtid.setText("")
                                    txtnom.setText("")
                                    txtid.requestFocus()
                                }

                                a.show()
                                break
                            }
                        }

                        if (!res) {
                            ocultarTeclado()
                            Toast.makeText(this@MainActivity, "Error. Id ($aux) No Encontrado. Imposible Modificar Nombre!!", Toast.LENGTH_SHORT).show()
                            txtid.setText("")
                            txtnom.setText("")
                            txtid.requestFocus()
                        } else if (res2) {
                            ocultarTeclado()
                            Toast.makeText(this@MainActivity, "Error. El Nombre ($nom) Ya Existe. Imposible Modificar Nombre En Uso!!", Toast.LENGTH_SHORT).show()
                            txtid.setText("")
                            txtnom.setText("")
                            txtid.requestFocus()
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                    }
                })
            }
        }
    }


    private fun botonEliminar() {
        btneli.setOnClickListener {
            if (txtid.text.toString().trim().isEmpty()) {
                ocultarTeclado()
                Toast.makeText(this@MainActivity, "Indique El Id Para Eliminar!!", Toast.LENGTH_SHORT).show()
                txtid.setText("")
                txtid.requestFocus()
            } else {
                val id = txtid.text.toString().toInt()
                val aux = id.toString()

                val db = FirebaseDatabase.getInstance()
                val dbref = db.getReference(Luchador::class.java.simpleName)

                dbref.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        var res = false
                        for (x in snapshot.children) {
                            if (x.child("id").value.toString().equals(aux, ignoreCase = true)) {
                                res = true

                                val a = AlertDialog.Builder(this@MainActivity)
                                a.setTitle("Pregunta")
                                a.setMessage("¿Está Seguro(a) De Querer Eliminar El Registro ($aux)?")
                                a.setCancelable(false)

                                a.setNegativeButton("Cancelar") { _, _ -> }

                                a.setPositiveButton("Aceptar") { _, _ ->
                                    x.ref.removeValue()
                                    listarLuchadores()
                                    ocultarTeclado()
                                    Toast.makeText(this@MainActivity, "Registro ($aux) Eliminado Correctamente!!", Toast.LENGTH_SHORT).show()
                                    txtid.setText("")
                                    txtnom.setText("")
                                    txtid.requestFocus()
                                }

                                a.show()
                                break
                            }
                        }

                        if (!res) {
                            ocultarTeclado()
                            Toast.makeText(this@MainActivity, "Error. Id ($aux) No Encontrado. Imposible Eliminar!!", Toast.LENGTH_SHORT).show()
                            txtid.setText("")
                            txtnom.setText("")
                            txtid.requestFocus()
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                    }
                })
            }
        }
    }
    private fun ocultarTeclado() {
        val view: View? = this.currentFocus
        if (view != null) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
        }
    }


}

