import React, { useState, useEffect } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { FaUserShield, FaSearch, FaUsers, FaChartBar, FaCog, FaSignOutAlt, FaSync } from 'react-icons/fa';
import { adminErrorMessage, adminService, clearAdminSession, hasAdminSession } from '../services/api';
import '../styles/admin.scss';

const AdminPanel = () => {
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selectedUser, setSelectedUser] = useState(null);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [searchTerm, setSearchTerm] = useState('');
  const { state } = useLocation();
  const [successMessage, setSuccessMessage] = useState(state?.adminRegistered ? 'Yeni yönetici hesabı oluşturuldu.' : '');
  
  const navigate = useNavigate();
  
  useEffect(() => {
    if (hasAdminSession()) {
      fetchUsers();
    }
  }, []);
  
  const fetchUsers = async () => {
    setLoading(true);
    try {
      const response = await adminService.getAllUsers();
      setUsers(response.data);
      setError('');
    } catch (err) {
      setError(adminErrorMessage(err, 'Kullanıcı listesi alınamadı.'));
    } finally {
      setLoading(false);
    }
  };
  
  const handleLogout = () => {
    clearAdminSession();
    navigate('/admin-login', { replace: true });
  };
  
  const handleDeleteUser = async (userId) => {
    if (selectedUser?.id !== userId || !confirmDelete) {
      setSelectedUser(users.find(user => user.id === userId));
      setConfirmDelete(true);
      return;
    }
    
    try {
      await adminService.deleteUser(userId);
      setUsers(users.filter(user => user.id !== userId));
      setSuccessMessage('Kullanıcı başarıyla silindi');
      setTimeout(() => setSuccessMessage(''), 3000);
    } catch (err) {
      setError(adminErrorMessage(err, 'Kullanıcı silinemedi. Lütfen tekrar deneyin.'));
    } finally {
      setSelectedUser(null);
      setConfirmDelete(false);
    }
  };
  
  const cancelDelete = () => {
    setSelectedUser(null);
    setConfirmDelete(false);
  };
  
  if (!hasAdminSession()) {
    return <Navigate to="/admin-login" replace state={{ sessionExpired: Boolean(error) }} />;
  }

  // Arama filtreleme
  const filteredUsers = users.filter(user => 
    user.username.toLowerCase().includes(searchTerm.toLowerCase()) ||
    user.email.toLowerCase().includes(searchTerm.toLowerCase()) ||
    user.isim.toLowerCase().includes(searchTerm.toLowerCase()) ||
    user.soyad.toLowerCase().includes(searchTerm.toLowerCase())
  );
  
  return (
    <div className="admin-panel">
      <header className="admin-header">
        <h1><FaUserShield /> Admin Paneli</h1>
        <button className="admin-logout-btn" onClick={handleLogout}>
          <FaSignOutAlt style={{ marginRight: '5px' }} /> Çıkış Yap
        </button>
      </header>
      
      <div className="admin-main">
        <div className="admin-sidebar">
          <div className="admin-info">
            <div className="admin-avatar">A</div>
            <div className="admin-role">Yönetici</div>
          </div>
          
          <ul className="admin-nav">
            <li className="active">
              <button><FaUsers style={{ marginRight: '10px' }} /> Kullanıcı Yönetimi</button>
            </li>
            <li>
              <button onClick={() => navigate('/admin-register')}><FaUserShield style={{ marginRight: '10px' }} /> Yeni Yönetici Oluştur</button>
            </li>
            <li>
              <button><FaChartBar style={{ marginRight: '10px' }} /> İstatistikler</button>
            </li>
            <li>
              <button><FaCog style={{ marginRight: '10px' }} /> Sistem Ayarları</button>
            </li>
          </ul>
        </div>
        
        <div className="admin-content">
          <div className="content-header">
            <h2><FaUsers style={{ marginRight: '10px' }} /> Kullanıcı Yönetimi</h2>
            <div className="search-box">
              <input 
                type="text" 
                placeholder="Kullanıcı ara..." 
                value={searchTerm}
                onChange={e => setSearchTerm(e.target.value)}
              />
              <FaSearch className="search-icon" />
            </div>
          </div>
          
          {error && (
            <div className="error-message">
              {error}
              <button onClick={fetchUsers}><FaSync /> Listeyi yenile</button>
            </div>
          )}
          
          {successMessage && (
            <div className="success-message">
              {successMessage}
            </div>
          )}
          
          {loading ? (
            <div className="loading-spinner">Yükleniyor...</div>
          ) : (
            <div className="users-table-container">
              <table className="users-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Profil</th>
                    <th>İsim Soyisim</th>
                    <th>Kullanıcı Adı</th>
                    <th>Email</th>
                    <th>Durum</th>
                    <th>Kayıt Tarihi</th>
                    <th>İşlemler</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredUsers.length === 0 ? (
                    <tr>
                      <td colSpan="8" className="no-user-message">Kullanıcı bulunamadı</td>
                    </tr>
                  ) : (
                    filteredUsers.map(user => (
                      <tr key={user.id} className={selectedUser?.id === user.id ? 'selected-row' : ''}>
                        <td>{user.id}</td>
                        <td>
                          <div className="user-avatar-small">
                            {user.profileImageUrl ? (
                              <img src={user.profileImageUrl} alt={user.username || 'Kullanıcı'} />
                            ) : (
                              <div className="avatar-placeholder">
                                {user && user.username ? user.username.charAt(0).toUpperCase() : '?'}
                              </div>
                            )}
                          </div>
                        </td>
                        <td>{user.isim} {user.soyad}</td>
                        <td>{user.username}</td>
                        <td>{user.email}</td>
                        <td>
                          <span className={`status-badge ${user.isOnline ? 'online' : 'offline'}`}>
                            {user.isOnline ? 'Çevrimiçi' : 'Çevrimdışı'}
                          </span>
                        </td>
                        <td>{new Date(user.createdAt).toLocaleDateString('tr-TR')}</td>
                        <td>
                          <div className="action-buttons">
                            <button 
                              className="delete-button"
                              onClick={() => handleDeleteUser(user.id)}
                            >
                              Sil
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          )}
          
          {confirmDelete && selectedUser && (
            <div className="delete-confirmation-modal">
              <div className="modal-content">
                <h3>Kullanıcı Silme Onayı</h3>
                <p>
                  <strong>{selectedUser.isim} {selectedUser.soyad}</strong> adlı kullanıcıyı silmek istediğinizden emin misiniz?
                </p>
                <p className="warning-text">Bu işlem geri alınamaz!</p>
                
                <div className="modal-actions">
                  <button 
                    className="cancel-button" 
                    onClick={cancelDelete}
                  >
                    İptal
                  </button>
                  <button 
                    className="confirm-delete-button" 
                    onClick={() => handleDeleteUser(selectedUser.id)}
                  >
                    Sil
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default AdminPanel;
